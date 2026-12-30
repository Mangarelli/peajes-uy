package uy.peajes.modelo;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;
import uy.peajes.modelo.bonificacion.Bonificacion;
import uy.peajes.modelo.estado.EstadoPropietario;
import uy.peajes.observador.Evento;
import uy.peajes.observador.Observable;

/**
 * Dueño de vehículos. Las diferencias de comportamiento según su situación
 * están delegadas en {@link EstadoPropietario} (patrón State).
 */
public class Propietario extends Observable implements Usuario {

    private static final DecimalFormatSymbols SEPARADORES = new DecimalFormatSymbols(Locale.GERMANY); // 1.234,5

    private final String cedula;
    private final String hashPassword;
    private final String nombre;
    private final BigDecimal saldoMinimo;
    private final List<Vehiculo> vehiculos = new CopyOnWriteArrayList<>();
    private final List<Transito> transitos = new CopyOnWriteArrayList<>();
    private final List<AsignacionBonificacion> asignaciones = new CopyOnWriteArrayList<>();
    private final List<Notificacion> notificaciones = new CopyOnWriteArrayList<>();
    private volatile BigDecimal saldo;
    private volatile EstadoPropietario estado;

    public Propietario(String cedula, String hashPassword, String nombre,
                       BigDecimal saldo, BigDecimal saldoMinimo, EstadoPropietario estado) {
        this.cedula = cedula;
        this.hashPassword = hashPassword;
        this.nombre = nombre;
        this.saldo = saldo;
        this.saldoMinimo = saldoMinimo;
        this.estado = estado;
    }

    // ---------- Tránsitos y saldo ----------

    public void registrarTransito(Transito transito, LocalDateTime ahora) throws PeajeException {
        estado.validarTransito();
        if (saldo.compareTo(transito.getMontoPagado()) < 0) {
            throw new PeajeException("Saldo insuficiente: $ " + enTexto(saldo));
        }
        saldo = saldo.subtract(transito.getMontoPagado());
        transitos.add(transito);
        notificar(ahora, "Pasaste por el puesto " + transito.getPuesto().getNombre()
                + " con el vehículo " + transito.getVehiculo().getMatricula());
        if (tieneSaldoBajo()) {
            notificar(ahora, "Tu saldo actual es de $ " + enTexto(saldo) + ". Te recomendamos hacer una recarga");
        }
        avisar(Evento.TRANSITO);
    }

    /** Carga un tránsito ya cobrado en el pasado: no toca el saldo ni genera notificaciones. */
    public void agregarTransitoHistorico(Transito transito) {
        transitos.add(transito);
    }

    public void recargar(BigDecimal monto, LocalDateTime ahora) {
        saldo = saldo.add(monto);
        notificar(ahora, "Recargaste $ " + enTexto(monto) + ". Tu saldo actual es de $ " + enTexto(saldo));
        avisar(Evento.SALDO);
    }

    public boolean tieneSaldoBajo() {
        return saldo.compareTo(saldoMinimo) < 0;
    }

    public long contarTransitos(Vehiculo vehiculo, Puesto puesto, LocalDate dia) {
        return transitos.stream().filter(t -> t.es(vehiculo, puesto, dia)).count();
    }

    // ---------- Bonificaciones ----------

    public void asignarBonificacion(Bonificacion bonificacion, Puesto puesto, LocalDateTime ahora) throws PeajeException {
        estado.validarAsignacionDeBonificacion();
        if (buscarAsignacion(puesto) != null) {
            throw new PeajeException("Ya tiene una bonificación asignada para ese puesto");
        }
        asignaciones.add(new AsignacionBonificacion(bonificacion, puesto, ahora));
        avisar(Evento.BONIFICACION);
    }

    public void quitarBonificacion(Puesto puesto) throws PeajeException {
        AsignacionBonificacion asignacion = buscarAsignacion(puesto);
        if (asignacion == null) {
            throw new PeajeException("No tiene una bonificación asignada para ese puesto");
        }
        asignaciones.remove(asignacion);
        avisar(Evento.BONIFICACION);
    }

    /** @return la bonificación aplicable hoy en el puesto, o null si no tiene o su estado no lo permite */
    public Bonificacion bonificacionVigentePara(Puesto puesto) {
        AsignacionBonificacion asignacion = buscarAsignacion(puesto);
        return asignacion == null || !estado.aplicaBonificaciones() ? null : asignacion.getBonificacion();
    }

    private AsignacionBonificacion buscarAsignacion(Puesto puesto) {
        return asignaciones.stream().filter(a -> a.getPuesto() == puesto).findFirst().orElse(null);
    }

    // ---------- Estado y notificaciones ----------

    public void cambiarEstado(EstadoPropietario nuevo, LocalDateTime ahora) throws PeajeException {
        if (estado == nuevo) {
            throw new PeajeException("El propietario ya está en estado " + nuevo.getNombre());
        }
        estado = nuevo;
        // Esta notificación se registra siempre, aunque el estado no admita notificaciones.
        notificaciones.add(new Notificacion(ahora,
                "Se ha cambiado tu estado en el sistema. Tu estado actual es " + nuevo.getNombre()));
        avisar(Evento.ESTADO);
    }

    public void borrarNotificaciones() throws PeajeException {
        if (notificaciones.isEmpty()) {
            throw new PeajeException("No hay notificaciones para borrar");
        }
        notificaciones.clear();
        avisar(Evento.NOTIFICACION);
    }

    private void notificar(LocalDateTime ahora, String mensaje) {
        if (estado.recibeNotificaciones()) {
            notificaciones.add(new Notificacion(ahora, mensaje));
        }
    }

    private static String enTexto(BigDecimal monto) {
        return new DecimalFormat("#,##0.##", SEPARADORES).format(monto);
    }

    // ---------- Consultas ----------

    public void agregarVehiculo(Vehiculo vehiculo) {
        vehiculos.add(vehiculo);
    }

    @Override public String getCedula() { return cedula; }
    @Override public String getNombre() { return nombre; }
    @Override public String getHashPassword() { return hashPassword; }
    public BigDecimal getSaldo() { return saldo; }
    public BigDecimal getSaldoMinimo() { return saldoMinimo; }
    public EstadoPropietario getEstado() { return estado; }
    public List<Vehiculo> getVehiculos() { return Collections.unmodifiableList(vehiculos); }
    public List<Transito> getTransitos() { return Collections.unmodifiableList(transitos); }
    public List<AsignacionBonificacion> getAsignaciones() { return Collections.unmodifiableList(asignaciones); }
    public List<Notificacion> getNotificaciones() { return Collections.unmodifiableList(notificaciones); }
}
