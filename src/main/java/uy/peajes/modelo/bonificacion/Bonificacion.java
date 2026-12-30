package uy.peajes.modelo.bonificacion;

import java.math.BigDecimal;
import java.math.RoundingMode;
import uy.peajes.modelo.Transito;

/** Regla de descuento (patrón Strategy). Para sumar una bonificación alcanza con crear otra subclase. */
public abstract class Bonificacion {

    private final String nombre;
    private final String descripcion;
    private final BigDecimal descuento;

    protected Bonificacion(String nombre, String descripcion, String descuento) {
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.descuento = new BigDecimal(descuento);
    }

    protected abstract boolean corresponde(Transito transito);

    public BigDecimal calcularDescuento(Transito transito) {
        return corresponde(transito)
                ? transito.getMontoTarifa().multiply(descuento).setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
    }

    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
}
