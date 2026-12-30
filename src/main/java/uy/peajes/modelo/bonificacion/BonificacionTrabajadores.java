package uy.peajes.modelo.bonificacion;

import java.time.DayOfWeek;
import uy.peajes.modelo.Transito;

public class BonificacionTrabajadores extends Bonificacion {

    public BonificacionTrabajadores() {
        super("Trabajadores", "80% de lunes a viernes.", "0.80");
    }

    @Override
    protected boolean corresponde(Transito transito) {
        return transito.getFechaHora().getDayOfWeek().compareTo(DayOfWeek.FRIDAY) <= 0;
    }
}
