package com.duoc.notixnuevo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.duoc.notixnuevo.data.Feriado
import com.duoc.notixnuevo.data.Tramite
import com.duoc.notixnuevo.data.Usuario
import com.duoc.notixnuevo.viewmodel.EstadoPantalla
import com.duoc.notixnuevo.viewmodel.NotixViewModel
import com.duoc.notixnuevo.viewmodel.esNotario
import com.duoc.notixnuevo.viewmodel.esPersona

private enum class Destino(val etiqueta: String, val icono: ImageVector) {
    TRAMITES("Trámites", Icons.AutoMirrored.Filled.List),
    ACTIVIDAD("Actividad", Icons.Default.Info),
    FERIADOS("Feriados", Icons.Default.DateRange),
    PERFIL("Perfil", Icons.Default.Person)
}

@Composable
fun PantallaNotix(vm: NotixViewModel) {
    Surface(Modifier.fillMaxSize(), color = FondoNotix) {
        Box(Modifier.fillMaxSize().safeDrawingPadding()) {
            val usuario = vm.estado.usuario
            if (usuario == null) {
                LoginScreen(vm)
            } else {
                Panel(vm, usuario)
            }
        }
    }
}

@Composable
private fun Panel(vm: NotixViewModel, usuario: Usuario) {
    val estado = vm.estado
    var destino by rememberSaveable(usuario.id) { mutableStateOf(Destino.TRAMITES) }
    var tramiteId by rememberSaveable(usuario.id) { mutableStateOf<Long?>(null) }
    var formulario by rememberSaveable(usuario.id) { mutableStateOf<Long?>(null) }
    var filtro by rememberSaveable(usuario.id) { mutableStateOf("Todos") }
    var consulta by rememberSaveable(usuario.id) { mutableStateOf("") }

    fun seleccionarDestino(nuevo: Destino) {
        vm.limpiarMensaje()
        destino = nuevo
    }
    fun editar(id: Long) {
        vm.limpiarMensaje()
        vm.seleccionarAdjunto(null)
        tramiteId = null
        formulario = id
    }

    val idFormulario = formulario
    if (idFormulario != null) {
        val tramite = estado.tramites.firstOrNull { it.id == idFormulario }
        if (idFormulario == 0L || tramite != null) {
            FormularioTramite(
                vm, tramite,
                onCerrar = { formulario = null; vm.seleccionarAdjunto(null); vm.limpiarMensaje() },
                onEnviar = {
                    formulario = null
                    vm.seleccionarAdjunto(null)
                    destino = Destino.TRAMITES
                    filtro = "Todos"
                    consulta = ""
                }
            )
            return
        }
    }

    BackHandler(enabled = destino != Destino.TRAMITES) { seleccionarDestino(Destino.TRAMITES) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val lateral = maxWidth >= 700.dp && maxHeight >= 320.dp
        Column(Modifier.fillMaxSize()) {
            Row(Modifier.weight(1f)) {
                if (lateral) {
                    NavigationRail(containerColor = Color.White) {
                        Destino.entries.forEach { item ->
                            NavigationRailItem(
                                selected = item == destino,
                                onClick = { seleccionarDestino(item) },
                                icon = { Icon(item.icono, contentDescription = null) },
                                label = { Text(item.etiqueta) }
                            )
                        }
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.TopCenter) {
                    val ancho = Modifier.widthIn(max = 940.dp).fillMaxWidth().fillMaxHeight()
                    when (destino) {
                        Destino.TRAMITES -> ListaTramites(
                            estado, usuario, ancho, filtro, consulta,
                            onFiltro = { filtro = it }, onConsulta = { consulta = it },
                            onActualizar = vm::cargarDatos, onCrear = { editar(0L) },
                            onAbrir = { vm.limpiarMensaje(); tramiteId = it.id }
                        )
                        Destino.ACTIVIDAD -> Actividad(estado, ancho, vm::cargarDatos) { id ->
                            vm.limpiarMensaje()
                            tramiteId = id
                        }
                        Destino.FERIADOS -> Feriados(estado, ancho, vm::cargarFeriados)
                        Destino.PERFIL -> Perfil(usuario, ancho, estado.cargando, vm::salir)
                    }
                }
            }
            if (!lateral) {
                NavigationBar(containerColor = Color.White) {
                    Destino.entries.forEach { item ->
                        NavigationBarItem(
                            selected = item == destino,
                            onClick = { seleccionarDestino(item) },
                            icon = { Icon(item.icono, contentDescription = null) },
                            label = { Text(item.etiqueta) }
                        )
                    }
                }
            }
        }
    }

    estado.tramites.firstOrNull { it.id == tramiteId }?.let { tramite ->
        DetalleTramite(vm, usuario, tramite, onCerrar = { tramiteId = null }, onCorregir = { editar(tramite.id) })
    }

}

@Composable
private fun ListaTramites(
    estado: EstadoPantalla,
    usuario: Usuario,
    modifier: Modifier,
    filtro: String,
    consulta: String,
    onFiltro: (String) -> Unit,
    onConsulta: (String) -> Unit,
    onActualizar: () -> Unit,
    onCrear: () -> Unit,
    onAbrir: (Tramite) -> Unit
) {
    val filtrados = remember(estado.tramites, filtro, consulta) {
        filtrarTramites(estado.tramites, filtro, consulta)
    }
    val notario = esNotario(usuario.tipo_usuario)
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(color = TintaNotix, shape = RoundedCornerShape(20.dp)) {
                Column(
                    Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text("Notix", color = Color(0xFFD5EADF), fontWeight = FontWeight.SemiBold)
                    Text(
                        if (notario) "Bandeja del notario" else "Mis trámites",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Serif, color = Color.White
                    )
                    Text("Hola, ${usuario.nombre}", color = Color.White)
                }
            }
        }
        if (esPersona(usuario.tipo_usuario)) {
            item {
                Button(onClick = onCrear, enabled = !estado.cargando, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                    Text("Nuevo trámite")
                }
            }
        }
        item {
            EncabezadoLista("Solicitudes", estado.cargando, onActualizar)
            if (estado.mensaje.isNotBlank()) Mensaje(estado.mensaje, estado.mensajeEsExito)
        }
        if (estado.tramites.isNotEmpty() || consulta.isNotEmpty()) {
            item {
                OutlinedTextField(
                    value = consulta,
                    onValueChange = onConsulta,
                    label = { Text("Buscar trámite") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = if (consulta.isNotBlank()) {
                        {
                            IconButton(onClick = { onConsulta("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpiar búsqueda")
                            }
                        }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Todos", "Pendiente", "Devuelto", "Aprobado")) { opcion ->
                    val cantidad = if (opcion == "Todos") estado.tramites.size else estado.tramites.count { it.estado == opcion }
                    FilterChip(
                        selected = filtro == opcion,
                        onClick = { onFiltro(opcion) },
                        label = { Text("$opcion · $cantidad") }
                    )
                }
            }
        }
        if (filtrados.isEmpty() && !estado.cargando) {
            item {
                val mensaje = when {
                    consulta.isNotBlank() -> "No encontramos trámites con esa búsqueda."
                    filtro != "Todos" -> "No hay trámites en este estado."
                    notario -> "Aquí aparecerán las solicitudes recibidas."
                    else -> "Aquí podrás seguir el estado de tu primera solicitud."
                }
                Vacio(mensaje)
            }
        }
        items(filtrados, key = { it.id }) { tramite ->
            OutlinedCard(onClick = { onAbrir(tramite) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Solicitud #${tramite.id}", Modifier.weight(1f), style = MaterialTheme.typography.labelMedium)
                        EstadoTramite(tramite.estado)
                    }
                    Text(tramite.tipo_tramite, style = MaterialTheme.typography.titleLarge)
                    Text(tramite.descripcion, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    if (!tramite.observacion.isNullOrBlank()) {
                        Text(tramite.observacion, color = AlertaNotix, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    }
                    if (tramite.documento_nombre != null) {
                        Text("PDF adjunto", color = VerdeNotix, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun Actividad(
    estado: EstadoPantalla,
    modifier: Modifier,
    onActualizar: () -> Unit,
    onAbrir: (Long) -> Unit
) {
    val movimientos = estado.tramites.flatMap { tramite -> tramite.historial.orEmpty().map { tramite to it } }
        .sortedByDescending { (_, movimiento) -> movimiento.fecha }
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            EncabezadoLista("Actividad", estado.cargando, onActualizar)
            if (estado.mensaje.isNotBlank()) Mensaje(estado.mensaje, estado.mensajeEsExito)
        }
        if (movimientos.isEmpty() && !estado.cargando) {
            item { Vacio("Aquí aparecerán los cambios de estado de tus solicitudes.") }
        }
        items(movimientos) { (tramite, movimiento) ->
            OutlinedCard(onClick = { onAbrir(tramite.id) }, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tramite.tipo_tramite, style = MaterialTheme.typography.titleMedium)
                    EstadoTramite(movimiento.estado)
                    movimiento.observacion?.let { Text(it) }
                    Text(fechaVisible(movimiento.fecha), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun Feriados(estado: EstadoPantalla, modifier: Modifier, onActualizar: () -> Unit) {
    val feriados = estado.feriados.sortedBy { it.fecha }
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            EncabezadoLista("Feriados de Chile", estado.cargandoFeriados, onActualizar)
            estado.errorFeriados?.let { Mensaje(it) }
        }
        if (feriados.isEmpty() && !estado.cargandoFeriados && estado.errorFeriados == null) {
            item { Vacio("No hay feriados en la consulta actual.") }
        }
        items(feriados) { feriado -> TarjetaFeriado(feriado) }
    }
}

@Composable
private fun TarjetaFeriado(feriado: Feriado) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(fechaVisible(feriado.fecha), color = VerdeNotix, style = MaterialTheme.typography.labelLarge)
            Text(feriado.nombre, style = MaterialTheme.typography.titleMedium)
            feriado.origen?.let { Text("Fuente $it", style = MaterialTheme.typography.bodySmall) }
        }
    }
}

@Composable
private fun Perfil(usuario: Usuario, modifier: Modifier, cargando: Boolean, onSalir: () -> Unit) {
    LazyColumn(modifier, contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text("Mi perfil", style = MaterialTheme.typography.headlineMedium) }
        item {
            OutlinedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(usuario.nombre, style = MaterialTheme.typography.titleLarge)
                    Text(usuario.correo)
                    Text(usuario.tipo_usuario, color = VerdeNotix)
                }
            }
        }
        item { TextButton(onClick = onSalir, enabled = !cargando) { Text("Cerrar sesión") } }
    }
}

@Composable
private fun EncabezadoLista(titulo: String, cargando: Boolean, onActualizar: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(titulo, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        IconButton(onClick = onActualizar, enabled = !cargando) {
            Icon(Icons.Default.Refresh, contentDescription = "Actualizar")
        }
    }
    if (cargando) LinearProgressIndicator(Modifier.fillMaxWidth())
}

@Composable
internal fun EstadoTramite(estado: String) {
    val fondo = when (estado) {
        "Aprobado" -> MaterialTheme.colorScheme.primaryContainer
        "Devuelto" -> FondoAlerta
        else -> Color(0xFFE4EDF9)
    }
    val texto = when (estado) {
        "Devuelto" -> AlertaNotix
        "Pendiente" -> Color(0xFF34527B)
        else -> TintaNotix
    }
    Surface(color = fondo, contentColor = texto, shape = RoundedCornerShape(50)) {
        Text(estado, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
internal fun Mensaje(texto: String, exito: Boolean = false) {
    Surface(
        color = if (exito) MaterialTheme.colorScheme.primaryContainer else FondoAlerta,
        contentColor = if (exito) VerdeNotix else AlertaNotix,
        shape = RoundedCornerShape(12.dp)
    ) {
        Text(texto, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Vacio(texto: String) {
    Surface(color = Color.White, shape = RoundedCornerShape(14.dp)) {
        Text(texto, Modifier.fillMaxWidth().padding(16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun fechaVisible(fecha: String): String {
    val partes = fecha.substringBefore("T").split("-")
    return if (partes.size == 3) "${partes[2]}/${partes[1]}/${partes[0]}" else fecha
}
