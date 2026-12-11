package com.duoc.notix.tramites;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.time.Instant;

@Embeddable
public class MovimientoTramite {
    @Column(nullable = false, length = 20)
    private String estado;

    @Column(nullable = false)
    private Instant fecha;

    @Column(length = 1000)
    private String observacion;

    protected MovimientoTramite() {}

    MovimientoTramite(String estado, String observacion) {
        this.estado = estado;
        this.observacion = observacion;
        this.fecha = Instant.now();
    }

    public String getEstado() { return estado; }
    public Instant getFecha() { return fecha; }
    public String getObservacion() { return observacion; }
}
