package uy.peajes.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import uy.peajes.modelo.Transito;

public record TransitoDto(String puesto, String matricula, String categoria, String propietario, LocalDateTime fecha,
                          BigDecimal tarifa, String bonificacion, BigDecimal descuento, BigDecimal pagado) {

    public static TransitoDto de(Transito t) {
        return new TransitoDto(t.getPuesto().getNombre(), t.getVehiculo().getMatricula(),
                t.getVehiculo().getCategoria().getNombre(), t.getPropietario().getNombre(), t.getFechaHora(),
                t.getMontoTarifa(), t.getBonificacion() == null ? null : t.getBonificacion().getNombre(),
                t.getMontoBonificacion(), t.getMontoPagado());
    }
}
