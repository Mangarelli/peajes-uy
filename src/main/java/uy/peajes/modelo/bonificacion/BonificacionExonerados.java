package uy.peajes.modelo.bonificacion;

import uy.peajes.modelo.Transito;

public class BonificacionExonerados extends Bonificacion {

    public BonificacionExonerados() {
        super("Exonerados", "No paga el tránsito.", "1.00");
    }

    @Override
    protected boolean corresponde(Transito transito) {
        return true;
    }
}
