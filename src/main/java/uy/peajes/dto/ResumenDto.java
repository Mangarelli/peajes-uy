package uy.peajes.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Function;
import uy.peajes.modelo.Propietario;
import uy.peajes.modelo.Puesto;
import uy.peajes.modelo.Transito;
import uy.peajes.servicios.Fachada;

/** Indicadores del panel de administración para un período. */
public record ResumenDto(BigDecimal recaudacion, BigDecimal bonificado, int transitos, long saldosBajos,
                         List<PorPuesto> porPuesto, List<PorEstado> porEstado, List<TransitoDto> ultimos) {

    private static final int CANTIDAD_ULTIMOS = 10;

    public record PorPuesto(String puesto, BigDecimal recaudacion, int transitos) { }

    public record PorEstado(String estado, long propietarios) { }

    public static ResumenDto de(Fachada f, List<Transito> transitos) {
        return new ResumenDto(
                sumar(transitos, Transito::getMontoPagado),
                sumar(transitos, Transito::getMontoBonificacion),
                transitos.size(),
                f.getPropietarios().stream().filter(Propietario::tieneSaldoBajo).count(),
                f.getPuestos().stream().map(p -> porPuesto(p, transitos)).toList(),
                f.getEstados().stream().map(e -> new PorEstado(e.getNombre(),
                        f.getPropietarios().stream().filter(p -> p.getEstado() == e).count())).toList(),
                transitos.stream().limit(CANTIDAD_ULTIMOS).map(TransitoDto::de).toList());
    }

    private static PorPuesto porPuesto(Puesto puesto, List<Transito> transitos) {
        List<Transito> delPuesto = transitos.stream().filter(t -> t.getPuesto() == puesto).toList();
        return new PorPuesto(puesto.getNombre(), sumar(delPuesto, Transito::getMontoPagado), delPuesto.size());
    }

    private static BigDecimal sumar(List<Transito> transitos, Function<Transito, BigDecimal> monto) {
        return transitos.stream().map(monto).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
