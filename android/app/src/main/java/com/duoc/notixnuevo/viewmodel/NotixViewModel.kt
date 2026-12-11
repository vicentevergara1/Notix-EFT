package com.duoc.notixnuevo.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.duoc.notixnuevo.data.Adjunto
import com.duoc.notixnuevo.data.Feriado
import com.duoc.notixnuevo.data.NotixRepository
import com.duoc.notixnuevo.data.Sesion
import com.duoc.notixnuevo.data.Tramite
import com.duoc.notixnuevo.data.Usuario
import com.google.gson.JsonParser
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class EstadoPantalla(
    val cargando: Boolean = false,
    val mensaje: String = "",
    val mensajeEsExito: Boolean = false,
    val usuario: Usuario? = null,
    val tramites: List<Tramite> = emptyList(),
    val feriados: List<Feriado> = emptyList(),
    val cargandoFeriados: Boolean = false,
    val errorFeriados: String? = null
)

class NotixViewModel(
    private val repositorio: NotixRepository = NotixRepository()
) : ViewModel() {
    var estado by mutableStateOf(EstadoPantalla())
        private set

    var borradorAdjunto by mutableStateOf<Adjunto?>(null)
        private set

    fun seleccionarAdjunto(adjunto: Adjunto?) {
        borradorAdjunto = adjunto
    }

    private var token: String? = null
    private var consultaFeriados: Job? = null

    private fun ejecutar(accion: suspend () -> Unit) {
        if (estado.cargando) return
        estado = estado.copy(cargando = true, mensaje = "", mensajeEsExito = false)
        viewModelScope.launch {
            try {
                accion()
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                if (error is HttpException && error.code() == 401 && token != null) {
                    cerrarSesion("Tu sesión venció. Ingresa nuevamente.")
                } else {
                    mostrarError(mensajeDeError(error))
                }
            } finally {
                estado = estado.copy(cargando = false)
            }
        }
    }

    private suspend fun iniciar(sesion: Sesion) {
        val tramites = repositorio.tramites(sesion.token)
        token = sesion.token
        estado = EstadoPantalla(cargando = true, usuario = sesion.usuario, tramites = tramites)
        cargarFeriados()
    }

    fun login(correo: String, password: String) {
        validarCredenciales(correo, password)?.let {
            mostrarError(it)
            return
        }
        ejecutar { iniciar(repositorio.login(correo, password)) }
    }

    fun registro(nombre: String, correo: String, password: String) {
        validarRegistro(nombre, correo, password)?.let {
            mostrarError(it)
            return
        }
        ejecutar { iniciar(repositorio.registrar(nombre, correo, password)) }
    }

    fun salir() {
        if (estado.cargando) return
        cerrarSesion()
    }

    private fun cerrarSesion(mensaje: String = "") {
        consultaFeriados?.cancel()
        token = null
        borradorAdjunto = null
        estado = EstadoPantalla(mensaje = mensaje)
    }

    private fun tokenActivo(): String = requireNotNull(token) { "Inicia sesión nuevamente." }

    fun cargarDatos() = ejecutar {
        val lista = repositorio.tramites(tokenActivo())
        estado = estado.copy(tramites = lista, mensaje = "Datos actualizados", mensajeEsExito = true)
    }

    fun cargarFeriados() {
        if (estado.cargandoFeriados || token == null) return
        estado = estado.copy(cargandoFeriados = true, errorFeriados = null)
        consultaFeriados = viewModelScope.launch {
            try {
                estado = estado.copy(feriados = repositorio.feriados())
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                estado = estado.copy(errorFeriados = "Los feriados no están disponibles. Puedes reintentar.")
            } finally {
                estado = estado.copy(cargandoFeriados = false)
            }
        }
    }

    fun crearTramite(
        tipo: String,
        descripcion: String,
        documento: Adjunto? = null,
        alGuardar: () -> Unit = {}
    ) {
        if (!esPersona(estado.usuario?.tipo_usuario.orEmpty())) {
            mostrarError("Solo una cuenta Persona puede crear un trámite.")
            return
        }
        validarTramite(tipo, descripcion)?.let {
            mostrarError(it)
            return
        }
        ejecutar {
            val creado = repositorio.crear(tokenActivo(), tipo, descripcion, documento)
            actualizarTramite(creado, "Tramite enviado")
            alGuardar()
        }
    }

    fun resolverTramite(
        id: Long,
        nuevoEstado: String,
        observacion: String,
        legibilidadConfirmada: Boolean = false,
        alGuardar: () -> Unit = {}
    ) {
        if (!esNotario(estado.usuario?.tipo_usuario.orEmpty())) {
            mostrarError("Solo el notario puede revisar trámites.")
            return
        }
        if (nuevoEstado != "Aprobado" && nuevoEstado != "Devuelto") {
            mostrarError("Estado no permitido.")
            return
        }
        if (nuevoEstado == "Devuelto" && observacion.isBlank()) {
            mostrarError("Escribe una observacion para devolver el trámite.")
            return
        }
        ejecutar {
            val actualizado = repositorio.resolver(
                tokenActivo(), id, nuevoEstado,
                observacion.takeIf { nuevoEstado == "Devuelto" },
                legibilidadConfirmada
            )
            actualizarTramite(actualizado, "Revisión guardada")
            alGuardar()
        }
    }

    fun reenviarTramite(tramite: Tramite, descripcion: String, documento: Adjunto, alGuardar: () -> Unit) {
        if (!esTramitePropio(tramite) || tramite.estado != "Devuelto") {
            mostrarError("Selecciona un trámite devuelto de tu cuenta.")
            return
        }
        validarTramite(tramite.tipo_tramite, descripcion)?.let {
            mostrarError(it)
            return
        }
        ejecutar {
            val actualizado = repositorio.reenviar(tokenActivo(), tramite.id, descripcion, documento)
            actualizarTramite(actualizado, "Trámite reenviado")
            alGuardar()
        }
    }

    fun eliminarTramite(tramite: Tramite, alEliminar: () -> Unit = {}) {
        if (!esTramitePropio(tramite)) {
            mostrarError("No puedes eliminar este trámite.")
            return
        }
        ejecutar {
            repositorio.eliminar(tokenActivo(), tramite.id)
            estado = estado.copy(
                tramites = estado.tramites.filterNot { it.id == tramite.id },
                mensaje = "Tramite eliminado",
                mensajeEsExito = true
            )
            alEliminar()
        }
    }

    suspend fun descargarDocumento(id: Long) = repositorio.descargarDocumento(tokenActivo(), id)

    fun limpiarMensaje() {
        estado = estado.copy(mensaje = "", mensajeEsExito = false)
    }

    private fun mostrarError(mensaje: String) {
        estado = estado.copy(mensaje = mensaje, mensajeEsExito = false)
    }

    private fun esTramitePropio(tramite: Tramite): Boolean {
        val usuario = estado.usuario ?: return false
        return esPersona(usuario.tipo_usuario) && tramite.usuario_id == usuario.id
    }

    private fun actualizarTramite(tramite: Tramite, mensaje: String) {
        estado = estado.copy(
            tramites = (estado.tramites.filterNot { it.id == tramite.id } + tramite).sortedByDescending { it.id },
            mensaje = mensaje,
            mensajeEsExito = true
        )
    }

    private fun mensajeDeError(error: Exception): String {
        if (error is IOException) return "Sin conexión con el servicio. Revisa la conexión y vuelve a intentar."
        if (error is HttpException) {
            val detalle = runCatching {
                error.response()?.errorBody()?.use { body ->
                    JsonParser.parseString(body.string()).asJsonObject.get("detail")?.asString
                }
            }.getOrNull()
            if (!detalle.isNullOrBlank()) return detalle
            return when (error.code()) {
                401 -> "Credenciales inválidas o sesión vencida. Inicia sesión para continuar."
                403 -> "Tu cuenta no tiene permiso para esta acción."
                409 -> "La solicitud cambió. Actualiza los trámites y vuelve a intentar."
                else -> "El servicio respondió con un error (HTTP ${error.code()})."
            }
        }
        return error.message ?: "No se pudo completar la operación."
    }
}
