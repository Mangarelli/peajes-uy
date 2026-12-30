package uy.peajes.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import uy.peajes.modelo.bonificacion.Bonificacion;

/** Pasada de un vehículo por un puesto. Calcula su propio descuento, porque es quien conoce todos los datos. */
public class Transito {

    private final Puesto puesto;
    private final Vehiculo vehiculo;
    private final LocalDateTime fechaHora;
    private final BigDecimal montoTarifa;
    private final BigDecimal montoBonificacion;
    private final Bonificacion bonificacion;

    public Transito(Puesto puesto, Vehiculo vehiculo, LocalDateTime fechaHora) throws PeajeException {
        this.puesto = puesto;
        this.vehiculo = vehiculo;
        this.fechaHora = fechaHora;
        this.montoTarifa = puesto.tarifaPara(vehiculo.getCategoria());
        Bonificacion vigente = getPropietario().bonificacionVigentePara(puesto);
        this.montoBonificacion = vigente == null ? BigDecimal.ZERO : vigente.calcularDescuento(this);
        this.bonificacion = montoBonificacion.signum() > 0 ? vigente : null;
    }

    public boolean es(Vehiculo otroVehiculo, Puesto otroPuesto, LocalDate dia) {
        return vehiculo == otroVehiculo && puesto == otroPuesto && fechaHora.toLocalDate().equals(dia);
    }

    public Puesto getPuesto() { return puesto; }
    public Vehiculo getVehiculo() { return vehiculo; }
    public Propietario getPropietario() { return vehiculo.getPropietario(); }
    public LocalDateTime getFechaHora() { return fechaHora; }
    public BigDecimal getMontoTarifa() { return montoTarifa; }
    public BigDecimal getMontoBonificacion() { return montoBonificacion; }
    public BigDecimal getMontoPagado() { return montoTarifa.subtract(montoBonificacion); }

    /** @return la bonificación que efectivamente descontó dinero, o null si no hubo descuento */
    public Bonificacion getBonificacion() { return bonificacion; }
}
