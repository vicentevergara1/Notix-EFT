package com.duoc.notix.tramites;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "documentos_tramite")
public class DocumentoTramite {
    @Id
    private Long tramiteId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tramite_id")
    private TramiteEntity tramite;

    @Lob
    private byte[] contenido;

    protected DocumentoTramite() {}

    DocumentoTramite(TramiteEntity tramite, byte[] contenido) {
        this.tramite = tramite;
        this.contenido = contenido;
    }

    byte[] getContenido() { return contenido; }

    void reemplazar(byte[] contenido) { this.contenido = contenido; }
}
