package uy.peajes.modelo;

import java.time.LocalDateTime;
import uy.peajes.modelo.bonificacion.Bonificacion;

public class AsignacionBonificacion {

    private final Bonificacion bonificacion;
    private final Puesto puesto;
    private final LocalDateTime fechaAsignada;

    public AsignacionBonificacion(Bonificacion bonificacion, Puesto puesto, LocalDateTime fechaAsignada) {
        this.bonificacion = bonificacion;
        this.puesto = puesto;
        this.fechaAsignada = fechaAsignada;
    }

    public Bonificacion getBonificacion() { return bonificacion; }
    public Puesto getPuesto() { return puesto; }
    public LocalDateTime getFechaAsignada() { return fechaAsignada; }
}
