package uy.peajes.dto;

import java.math.BigDecimal;
import java.util.List;
import uy.peajes.modelo.Transito;
import uy.peajes.modelo.Vehiculo;

public record VehiculoDto(String matricula, String modelo, String color, String categoria,
                          int transitos, BigDecimal totalGastado) {

    public static VehiculoDto de(Vehiculo v) {
        List<Transito> propios = v.getPropietario().getTransitos().stream().filter(t -> t.getVehiculo() == v).toList();
        BigDecimal total = propios.stream().map(Transito::getMontoPagado).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new VehiculoDto(v.getMatricula(), v.getModelo(), v.getColor(), v.getCategoria().getNombre(),
                propios.size(), total);
    }
}
