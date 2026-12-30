package uy.peajes.modelo;

import java.math.BigDecimal;

public class Tarifa {

    private final Categoria categoria;
    private final BigDecimal monto;

    public Tarifa(Categoria categoria, BigDecimal monto) {
        this.categoria = categoria;
        this.monto = monto;
    }

    public Categoria getCategoria() { return categoria; }
    public BigDecimal getMonto() { return monto; }
}
