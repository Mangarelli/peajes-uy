package uy.peajes.dto;

import java.math.BigDecimal;
import java.util.List;
import uy.peajes.modelo.Propietario;

public record PropietarioDto(String cedula, String nombre, String estado, String detalleEstado,
                             BigDecimal saldo, BigDecimal saldoMinimo, boolean saldoBajo,
                             List<VehiculoDto> vehiculos, List<BonificacionAsignadaDto> bonificaciones) {

    public static PropietarioDto de(Propietario p) {
        return new PropietarioDto(p.getCedula(), p.getNombre(), p.getEstado().getNombre(), p.getEstado().getDescripcion(),
                p.getSaldo(), p.getSaldoMinimo(), p.tieneSaldoBajo(),
                p.getVehiculos().stream().map(VehiculoDto::de).toList(),
                p.getAsignaciones().stream().map(BonificacionAsignadaDto::de).toList());
    }
}
