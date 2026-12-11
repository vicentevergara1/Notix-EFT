package com.duoc.notixnuevo.ui

import com.duoc.notixnuevo.data.Tramite
import java.text.Normalizer
import java.util.Locale

private val tildes = Regex("\\p{M}+")
private val espacios = Regex("\\s+")

internal fun filtrarTramites(lista: List<Tramite>, estado: String, consulta: String): List<Tramite> {
    val palabras = normalizar(consulta).trim().split(espacios).filter(String::isNotEmpty)
    return lista.filter { tramite ->
        if (estado != "Todos" && tramite.estado != estado) return@filter false
        if (palabras.isEmpty()) return@filter true
        val campos = normalizar(
            "solicitud #${tramite.id} ${tramite.tipo_tramite} ${tramite.descripcion} ${tramite.documento_nombre.orEmpty()}"
        )
        palabras.all { it in campos }
    }
}

private fun normalizar(texto: String): String =
    tildes.replace(Normalizer.normalize(texto, Normalizer.Form.NFD), "").lowercase(Locale.ROOT)
