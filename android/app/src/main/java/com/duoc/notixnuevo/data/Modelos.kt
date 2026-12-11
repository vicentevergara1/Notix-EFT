package com.duoc.notixnuevo.data

data class Usuario(
    val id: Long,
    val nombre: String,
    val correo: String,
    val tipo_usuario: String
)

data class Tramite(
    val id: Long,
    val usuario_id: Long,
    val tipo_tramite: String,
    val descripcion: String,
    val estado: String,
    val observacion: String? = null,
    val documento_nombre: String? = null,
    val documento_bytes: Int? = null,
    val historial: List<Movimiento>? = null
)

data class Movimiento(val estado: String, val fecha: String, val observacion: String? = null)
data class Adjunto(val nombre: String, val contenidoBase64: String)

data class Feriado(
    val id: Long,
    val nombre: String,
    val fecha: String,
    val pais: String,
    val origen: String? = null
)

data class LoginRequest(val correo: String, val password: String)
data class RegistroRequest(val nombre: String, val correo: String, val password: String)
data class TokenResponse(val authToken: String)
data class CrearTramiteRequest(
    val tipo_tramite: String,
    val descripcion: String,
    val documento: Adjunto? = null
)
data class ReenviarTramiteRequest(val descripcion: String, val documento: Adjunto)
data class CambiarEstadoRequest(
    val estado: String,
    val observacion: String? = null,
    val legibilidadConfirmada: Boolean = false
)
data class Sesion(val token: String, val usuario: Usuario)
