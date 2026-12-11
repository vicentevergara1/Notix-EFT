package com.duoc.notixnuevo.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.duoc.notixnuevo.data.Tramite
import com.duoc.notixnuevo.data.Usuario
import com.duoc.notixnuevo.viewmodel.NotixViewModel
import com.duoc.notixnuevo.viewmodel.esNotario
import com.duoc.notixnuevo.viewmodel.esPersona

@Composable
internal fun FormularioTramite(vm: NotixViewModel, tramite: Tramite?, onCerrar: () -> Unit) {
    var tipo by rememberSaveable(tramite?.id) { mutableStateOf(tramite?.tipo_tramite.orEmpty()) }
    var descripcion by rememberSaveable(tramite?.id) { mutableStateOf(tramite?.descripcion.orEmpty()) }
    var leyendo by remember { mutableStateOf(false) }
    var errorPdf by rememberSaveable { mutableStateOf<String?>(null) }
    val estado = vm.estado
    val adjunto = vm.borradorAdjunto

    AlertDialog(
        onDismissRequest = { if (!estado.cargando) onCerrar() },
        title = { Text(if (tramite == null) "Nuevo trámite" else "Corregir solicitud #${tramite.id}") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                tramite?.observacion?.let { Mensaje(it) }
                OutlinedTextField(
                    tipo, { tipo = it.take(255) }, label = { Text("Tipo de trámite") },
                    enabled = tramite == null && !estado.cargando,
                    singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    descripcion, { descripcion = it.take(2000) }, label = { Text("Descripción") },
                    enabled = !estado.cargando,
                    minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth()
                )
                Text("Adjunta un PDF de hasta 5 MB.", style = MaterialTheme.typography.bodyMedium)
                SelectorPdf(
                    nombre = adjunto?.nombre,
                    habilitado = !leyendo && !estado.cargando,
                    onLeer = { leyendo = it },
                    onSeleccionado = { vm.seleccionarAdjunto(it); errorPdf = null },
                    onError = { errorPdf = it }
                )
                errorPdf?.let { Mensaje(it) }
                if (estado.mensaje.isNotBlank()) Mensaje(estado.mensaje)
                if (leyendo || estado.cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = !leyendo && !estado.cargando,
                onClick = {
                    if (adjunto == null) {
                        errorPdf = "Selecciona el PDF para enviar la solicitud."
                    } else if (tramite == null) {
                        vm.crearTramite(tipo, descripcion, adjunto, onCerrar)
                    } else {
                        vm.reenviarTramite(tramite, descripcion, adjunto, onCerrar)
                    }
                }
            ) { Text(if (tramite == null) "Enviar solicitud" else "Reenviar solicitud") }
        },
        dismissButton = { TextButton(onClick = onCerrar, enabled = !estado.cargando) { Text("Cancelar") } }
    )
}

private enum class Accion { VER, DEVOLVER, ELIMINAR }

@Composable
internal fun DetalleTramite(
    vm: NotixViewModel,
    usuario: Usuario,
    tramite: Tramite,
    onCerrar: () -> Unit,
    onCorregir: () -> Unit
) {
    var accion by rememberSaveable(tramite.id) { mutableStateOf(Accion.VER) }
    var observacion by rememberSaveable(tramite.id) { mutableStateOf("") }
    var legible by rememberSaveable(tramite.id) { mutableStateOf(false) }
    var abrirPdf by rememberSaveable(tramite.id) { mutableStateOf(false) }
    val tienePdf = tramite.documento_nombre != null
    val cargando = vm.estado.cargando
    val revisar = esNotario(usuario.tipo_usuario) && tramite.estado == "Pendiente"
    val esPropio = esPersona(usuario.tipo_usuario) && usuario.id == tramite.usuario_id

    fun volver() {
        if (cargando) return
        vm.limpiarMensaje()
        if (accion == Accion.VER) onCerrar() else accion = Accion.VER
    }

    AlertDialog(
        onDismissRequest = ::volver,
        title = {
            Text(when (accion) {
                Accion.VER -> "Solicitud #${tramite.id}"
                Accion.DEVOLVER -> "Devolver solicitud"
                Accion.ELIMINAR -> "Eliminar solicitud"
            })
        },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (accion) {
                    Accion.VER -> {
                        EstadoTramite(tramite.estado)
                        Text(tramite.tipo_tramite, style = MaterialTheme.typography.titleLarge)
                        Text(tramite.descripcion)
                        tramite.observacion?.let { Mensaje(it) }
                        if (tienePdf) {
                            OutlinedButton(onClick = { abrirPdf = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Abrir ${tramite.documento_nombre}")
                            }
                        } else {
                            Text("Esta solicitud no tiene un PDF guardado.", style = MaterialTheme.typography.bodySmall)
                        }
                        if (revisar) {
                            Row(
                                Modifier.fillMaxWidth().toggleable(
                                    value = legible,
                                    enabled = !cargando,
                                    role = Role.Checkbox,
                                    onValueChange = { legible = it }
                                ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Checkbox(legible, null)
                                Text(if (tienePdf) "Confirmo que el PDF es legible." else "Confirmo que revisé la solicitud.")
                            }
                            TextButton(onClick = { accion = Accion.DEVOLVER }, enabled = !cargando) {
                                Text("Devolver con observaciones")
                            }
                        }
                        if (esPropio && tramite.estado == "Devuelto") {
                            OutlinedButton(onClick = onCorregir, modifier = Modifier.fillMaxWidth()) {
                                Text("Corregir y reenviar")
                            }
                        }
                        val historial = tramite.historial.orEmpty()
                        if (historial.isNotEmpty()) {
                            Text("Historial", style = MaterialTheme.typography.titleMedium)
                            historial.asReversed().forEach { evento ->
                                Text("${evento.estado} · ${fechaVisible(evento.fecha)}",
                                    style = MaterialTheme.typography.bodyMedium)
                                evento.observacion?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                        if (esPropio && tramite.estado != "Aprobado") {
                            TextButton(onClick = { accion = Accion.ELIMINAR }, enabled = !cargando) {
                                Text("Eliminar solicitud", color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                    Accion.DEVOLVER -> {
                        OutlinedTextField(
                            observacion, { observacion = it.take(1000) },
                            label = { Text("Motivo de devolución") },
                            enabled = !cargando, minLines = 3, maxLines = 5,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    Accion.ELIMINAR -> Text("¿Quieres eliminar la solicitud #${tramite.id} y su documento?")
                }
                if (vm.estado.mensaje.isNotBlank()) Mensaje(vm.estado.mensaje)
                if (cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            when (accion) {
                Accion.VER -> if (revisar) {
                    Button(
                        onClick = { vm.resolverTramite(tramite.id, "Aprobado", "", legible, onCerrar) },
                        enabled = legible && !cargando
                    ) { Text("Aprobar trámite") }
                } else {
                    TextButton(onClick = ::volver, enabled = !cargando) { Text("Cerrar") }
                }
                Accion.DEVOLVER -> Button(
                    onClick = { vm.resolverTramite(tramite.id, "Devuelto", observacion, alGuardar = onCerrar) },
                    enabled = observacion.isNotBlank() && !cargando
                ) { Text("Devolver") }
                Accion.ELIMINAR -> Button(
                    onClick = { vm.eliminarTramite(tramite, onCerrar) },
                    enabled = !cargando
                ) { Text("Eliminar") }
            }
        },
        dismissButton = if (revisar || accion != Accion.VER) {
            { TextButton(onClick = ::volver, enabled = !cargando) { Text(if (accion == Accion.VER) "Cerrar" else "Cancelar") } }
        } else null
    )
    if (abrirPdf && tienePdf) {
        VisorPdf(tramite, vm::descargarDocumento) { abrirPdf = false }
    }
}
