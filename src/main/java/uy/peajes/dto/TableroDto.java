package uy.peajes.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import uy.peajes.modelo.Propietario;
import uy.peajes.modelo.Transito;

/** Todo lo que muestra el tablero de un propietario. */
public record TableroDto(PropietarioDto propietario, BigDecimal totalAhorrado, List<GastoMensual> gastoMensual,
                         List<TransitoDto> transitos, List<NotificacionDto> notificaciones) {

    private static final int MESES = 6;

    public record GastoMensual(YearMonth mes, BigDecimal total, long transitos) { }

    public record NotificacionDto(LocalDateTime fecha, String mensaje) { }

    public static TableroDto de(Propietario p, LocalDate hoy) {
        List<Transito> transitos = p.getTransitos().stream()
                .sorted(Comparator.comparing(Transito::getFechaHora).reversed()).toList();
        BigDecimal ahorrado = transitos.stream().map(Transito::getMontoBonificacion).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new TableroDto(PropietarioDto.de(p), ahorrado, gastoMensual(transitos, YearMonth.from(hoy)),
                transitos.stream().map(TransitoDto::de).toList(), notificaciones(p));
    }

    private static List<GastoMensual> gastoMensual(List<Transito> transitos, YearMonth actual) {
        List<GastoMensual> meses = new ArrayList<>();
        for (int i = MESES - 1; i >= 0; i--) {
            YearMonth mes = actual.minusMonths(i);
            List<Transito> delMes = transitos.stream().filter(t -> YearMonth.from(t.getFechaHora()).equals(mes)).toList();
            meses.add(new GastoMensual(mes,
                    delMes.stream().map(Transito::getMontoPagado).reduce(BigDecimal.ZERO, BigDecimal::add), delMes.size()));
        }
        return meses;
    }

    /** Se invierte el orden de llegada en vez de ordenar por fecha: varias pueden compartir el mismo instante. */
    private static List<NotificacionDto> notificaciones(Propietario p) {
        List<NotificacionDto> lista = new ArrayList<>(p.getNotificaciones().stream()
                .map(n -> new NotificacionDto(n.getFechaHora(), n.getMensaje())).toList());
        Collections.reverse(lista);
        return lista;
    }
}
