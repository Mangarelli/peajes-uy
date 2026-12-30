package uy.peajes.modelo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Puesto {

    private final String nombre;
    private final String direccion;
    private final List<Tarifa> tarifas = new ArrayList<>();

    public Puesto(String nombre, String direccion) {
        this.nombre = nombre;
        this.direccion = direccion;
    }

    public void agregarTarifa(Tarifa tarifa) {
        tarifas.add(tarifa);
    }

    public BigDecimal tarifaPara(Categoria categoria) throws PeajeException {
        return tarifas.stream()
                .filter(t -> t.getCategoria() == categoria)
                .map(Tarifa::getMonto)
                .findFirst()
                .orElseThrow(() -> new PeajeException("El puesto no tiene tarifa para la categoría " + categoria.getNombre()));
    }

    public String getNombre() { return nombre; }
    public String getDireccion() { return direccion; }
    public List<Tarifa> getTarifas() { return Collections.unmodifiableList(tarifas); }
}
