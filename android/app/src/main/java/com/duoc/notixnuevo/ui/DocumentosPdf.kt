package com.duoc.notixnuevo.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.duoc.notixnuevo.data.Adjunto
import com.duoc.notixnuevo.data.Tramite
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.ResponseBody

private const val MAX_PDF = 5 * 1024 * 1024

@Composable
internal fun SelectorPdf(
    nombre: String?,
    habilitado: Boolean,
    onLeer: (Boolean) -> Unit,
    onSeleccionado: (Adjunto) -> Unit,
    onError: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val selector = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            onLeer(true)
            scope.launch {
                try {
                    onSeleccionado(leerPdf(context, uri))
                } catch (error: CancellationException) {
                    throw error
                } catch (error: IllegalArgumentException) {
                    onError(error.message ?: "Selecciona un PDF válido.")
                } catch (_: Exception) {
                    onError("No se pudo leer el archivo. Prueba con otro PDF.")
                } finally {
                    onLeer(false)
                }
            }
        }
    }
    OutlinedButton(
        onClick = { selector.launch("application/pdf") },
        enabled = habilitado,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(nombre?.let { "Cambiar PDF · $it" } ?: "Seleccionar PDF")
    }
}

private suspend fun leerPdf(context: Context, uri: Uri): Adjunto = withContext(Dispatchers.IO) {
    val resolver = context.contentResolver
    val nombre = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
        ?.use { if (it.moveToFirst()) it.getString(0) else null }
        ?.substringAfterLast('/')
        ?.substringAfterLast('\\')
        ?.filterNot { it.isISOControl() }
        ?.trim()
        ?.take(180)
        ?.takeIf { it.isNotBlank() } ?: "documento.pdf"
    val bytes = requireNotNull(resolver.openInputStream(uri)) { "No se pudo abrir el archivo." }.use { input ->
        val salida = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        while (true) {
            val leidos = input.read(buffer)
            if (leidos == -1) break
            require(salida.size() + leidos <= MAX_PDF) { "El PDF supera el máximo de 5 MB." }
            salida.write(buffer, 0, leidos)
        }
        salida.toByteArray()
    }
    require(bytes.size >= 5 && String(bytes, 0, 5, Charsets.US_ASCII) == "%PDF-") {
        "Selecciona un archivo PDF válido."
    }
    Adjunto(nombre, Base64.encodeToString(bytes, Base64.NO_WRAP))
}

@Composable
internal fun VisorPdf(
    tramite: Tramite,
    descargar: suspend (Long) -> ResponseBody,
    onCerrar: () -> Unit
) {
    val context = LocalContext.current
    val archivo = remember(tramite.id) { File(context.cacheDir, "notix-${UUID.randomUUID()}.pdf") }
    var descargado by remember(archivo) { mutableStateOf(false) }
    var error by remember(archivo) { mutableStateOf<String?>(null) }
    var pagina by remember(archivo) { mutableIntStateOf(0) }
    var total by remember(archivo) { mutableIntStateOf(0) }
    var bitmap by remember(archivo) { mutableStateOf<Bitmap?>(null) }

    DisposableEffect(archivo) { onDispose { archivo.delete() } }
    LaunchedEffect(archivo) {
        try {
            withContext(Dispatchers.IO) {
                descargar(tramite.id).use { respuesta ->
                    archivo.outputStream().use { respuesta.byteStream().copyTo(it) }
                }
            }
            descargado = true
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            error = "No se pudo descargar el documento. Revisa la conexión y vuelve a abrirlo."
        }
    }
    LaunchedEffect(descargado, pagina) {
        if (!descargado) return@LaunchedEffect
        bitmap = null
        try {
            val (imagen, cantidad) = withContext(Dispatchers.IO) { renderizarPagina(archivo, pagina) }
            bitmap = imagen
            total = cantidad
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            error = "Este PDF no se puede abrir. Puede estar dañado o protegido con contraseña."
        }
    }

    AlertDialog(
        onDismissRequest = onCerrar,
        title = { Text(tramite.documento_nombre ?: "Documento PDF", maxLines = 2) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val imagen = bitmap
                when {
                    error != null -> Text(error.orEmpty(), color = MaterialTheme.colorScheme.error)
                    imagen == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    else -> Box(
                        Modifier.fillMaxWidth().heightIn(max = 460.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            imagen.asImageBitmap(),
                            contentDescription = "Página ${pagina + 1} del documento",
                            modifier = Modifier.aspectRatio(imagen.width.toFloat() / imagen.height)
                        )
                    }
                }
                if (total > 1 && error == null) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { pagina-- }, enabled = pagina > 0) { Text("Anterior") }
                        Text("${pagina + 1}/$total")
                        TextButton(onClick = { pagina++ }, enabled = pagina + 1 < total) { Text("Siguiente") }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onCerrar) { Text("Cerrar PDF") } }
    )
}

private fun renderizarPagina(archivo: File, pagina: Int): Pair<Bitmap, Int> {
    val descriptor = ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY)
    val renderer = try {
        PdfRenderer(descriptor)
    } catch (exception: Exception) {
        descriptor.close()
        throw exception
    }
    renderer.use { pdf ->
        pdf.openPage(pagina).use { hoja ->
            val escala = 1400f / maxOf(hoja.width, hoja.height)
            val imagen = Bitmap.createBitmap(
                (hoja.width * escala).toInt().coerceAtLeast(1),
                (hoja.height * escala).toInt().coerceAtLeast(1),
                Bitmap.Config.ARGB_8888
            )
            imagen.eraseColor(android.graphics.Color.WHITE)
            hoja.render(imagen, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return imagen to pdf.pageCount
        }
    }
}
