package uy.peajes.dto;

import java.math.BigDecimal;
import java.util.List;
import uy.peajes.modelo.Administrador;
import uy.peajes.modelo.Puesto;
import uy.peajes.servicios.Fachada;

/** Datos fijos que necesita el panel de administración para armar sus formularios. */
public record CatalogoDto(String administrador, List<PuestoDto> puestos, List<OpcionDto> estados,
                          List<OpcionDto> bonificaciones, List<VehiculoRegistradoDto> vehiculos) {

    public record OpcionDto(String nombre, String descripcion) { }

    public record TarifaDto(String categoria, BigDecimal monto) { }

    public record PuestoDto(String nombre, String direccion, List<TarifaDto> tarifas) {
        static PuestoDto de(Puesto p) {
            return new PuestoDto(p.getNombre(), p.getDireccion(), p.getTarifas().stream()
                    .map(t -> new TarifaDto(t.getCategoria().getNombre(), t.getMonto())).toList());
        }
    }

    public record VehiculoRegistradoDto(String matricula, String modelo, String categoria, String propietario) { }

    public static CatalogoDto de(Fachada f, Administrador administrador) {
        return new CatalogoDto(administrador.getNombre(),
                f.getPuestos().stream().map(PuestoDto::de).toList(),
                f.getEstados().stream().map(e -> new OpcionDto(e.getNombre(), e.getDescripcion())).toList(),
                f.getBonificaciones().stream().map(b -> new OpcionDto(b.getNombre(), b.getDescripcion())).toList(),
                f.getVehiculos().stream().map(v -> new VehiculoRegistradoDto(v.getMatricula(), v.getModelo(),
                        v.getCategoria().getNombre(), v.getPropietario().getNombre())).toList());
    }
}
