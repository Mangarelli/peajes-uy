package uy.peajes.dto;

import java.time.LocalDateTime;
import uy.peajes.modelo.AsignacionBonificacion;

public record BonificacionAsignadaDto(String bonificacion, String descripcion, String puesto, LocalDateTime fecha) {

    public static BonificacionAsignadaDto de(AsignacionBonificacion a) {
        return new BonificacionAsignadaDto(a.getBonificacion().getNombre(), a.getBonificacion().getDescripcion(),
                a.getPuesto().getNombre(), a.getFechaAsignada());
    }
}
