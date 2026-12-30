package uy.peajes.modelo.bonificacion;

import uy.peajes.modelo.Transito;

public class BonificacionFrecuentes extends Bonificacion {

    public BonificacionFrecuentes() {
        super("Frecuentes", "50% desde el segundo tránsito del día con el mismo vehículo.", "0.50");
    }

    @Override
    protected boolean corresponde(Transito t) {
        return t.getPropietario().contarTransitos(t.getVehiculo(), t.getPuesto(), t.getFechaHora().toLocalDate()) > 0;
    }
}
