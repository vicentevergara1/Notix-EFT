package com.duoc.notixnuevo.ui

import com.duoc.notixnuevo.data.Tramite
import org.junit.Assert.assertEquals
import org.junit.Test

class BuscarTramitesTest {
    private val solicitud = Tramite(
        42, 1, "Declaración jurada", "Rectificación de antecedentes",
        "Devuelto", documento_nombre = "Anexo Santiago.pdf"
    )
    private val otro = Tramite(56, 1, "Poder simple", "Antecedentes", "Aprobado")
    private val lista = listOf(solicitud, otro)

    @Test fun buscaPorNumeroTipoYAdjuntoSinDistinguirTildes() {
        assertEquals(listOf(solicitud), filtrarTramites(lista, "Todos", "#42 DECLARACION santiago"))
    }

    @Test fun laBusquedaRespetaElFiltroDeEstado() {
        assertEquals(listOf(otro), filtrarTramites(lista, "Aprobado", "antecedentes"))
        assertEquals(emptyList<Tramite>(), filtrarTramites(lista, "Aprobado", "jurada"))
    }

    @Test fun limpiarConsultaConservaElFiltro() {
        assertEquals(listOf(solicitud), filtrarTramites(lista, "Devuelto", "  "))
    }
}
