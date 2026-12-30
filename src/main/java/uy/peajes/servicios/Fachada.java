package uy.peajes.servicios;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import uy.peajes.modelo.Administrador;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.PeajeException.Tipo;
import uy.peajes.modelo.Propietario;
import uy.peajes.modelo.Puesto;
import uy.peajes.modelo.Transito;
import uy.peajes.modelo.Vehiculo;
import uy.peajes.modelo.bonificacion.Bonificacion;
import uy.peajes.modelo.estado.EstadoPropietario;
import uy.peajes.observador.Evento;
import uy.peajes.observador.Observable;
import uy.peajes.observador.Observador;

/**
 * Único punto de entrada a la lógica. Observa a todos los propietarios y reenvía sus
 * avisos, así los paneles de administración se suscriben a un solo objeto.
 *
 * Las operaciones que modifican datos son synchronized: dos tránsitos simultáneos
 * no pueden gastar el mismo saldo.
 */
@Service
public class Fachada extends Observable implements Observador {

    private static final BigDecimal RECARGA_MAXIMA = new BigDecimal("50000");

    private final SistemaAcceso acceso;
    private final SistemaPropietarios propietarios;
    private final SistemaPuestos puestos;
    private final SistemaTransitos transitos;
    private final Clock reloj;

    public Fachada(SistemaAcceso acceso, SistemaPropietarios propietarios,
                   SistemaPuestos puestos, SistemaTransitos transitos, Clock reloj) {
        this.acceso = acceso;
        this.propietarios = propietarios;
        this.puestos = puestos;
        this.transitos = transitos;
        this.reloj = reloj;
    }

    @Override
    public void actualizar(Evento evento, Observable origen) {
        avisar(evento);
    }

    // ---------- Acceso ----------

    public Propietario ingresarPropietario(String cedula, String password) throws PeajeException {
        Propietario propietario = propietarios.buscarONull(cedula);
        acceso.validarIngreso(propietario, password);
        return propietario;
    }

    public Administrador ingresarAdministrador(String cedula, String password) throws PeajeException {
        return acceso.ingresarAdministrador(cedula, password);
    }

    public Administrador buscarAdministrador(String cedula) {
        return acceso.buscarAdministrador(cedula);
    }

    // ---------- Propietarios ----------

    public Propietario buscarPropietario(String cedula) throws PeajeException {
        return propietarios.buscar(cedula);
    }

    public synchronized void recargar(String cedula, BigDecimal monto) throws PeajeException {
        if (monto == null || monto.signum() <= 0 || monto.stripTrailingZeros().scale() > 2) {
            throw new PeajeException(Tipo.DATOS_INVALIDOS, "Ingresá un monto mayor a cero");
        }
        if (monto.compareTo(RECARGA_MAXIMA) > 0) {
            throw new PeajeException(Tipo.DATOS_INVALIDOS, "El máximo por recarga es $ " + RECARGA_MAXIMA);
        }
        propietarios.buscar(cedula).recargar(monto, ahora());
    }

    public synchronized void borrarNotificaciones(String cedula) throws PeajeException {
        propietarios.buscar(cedula).borrarNotificaciones();
    }

    public synchronized Propietario cambiarEstado(String cedula, String estado) throws PeajeException {
        Propietario propietario = propietarios.buscar(cedula);
        propietario.cambiarEstado(propietarios.buscarEstado(estado), ahora());
        return propietario;
    }

    public synchronized Propietario asignarBonificacion(String cedula, String bonificacion, String puesto) throws PeajeException {
        Propietario propietario = propietarios.buscar(cedula);
        propietario.asignarBonificacion(propietarios.buscarBonificacion(bonificacion), puestos.buscar(puesto), ahora());
        return propietario;
    }

    public synchronized Propietario quitarBonificacion(String cedula, String puesto) throws PeajeException {
        Propietario propietario = propietarios.buscar(cedula);
        propietario.quitarBonificacion(puestos.buscar(puesto));
        return propietario;
    }

    // ---------- Tránsitos ----------

    public synchronized Transito registrarTransito(String puesto, String matricula, LocalDateTime fecha) throws PeajeException {
        return transitos.registrar(puestos.buscar(puesto), matricula, fecha, ahora());
    }

    /** @return todos los tránsitos desde la fecha indicada, del más reciente al más antiguo */
    public List<Transito> getTransitosDesde(LocalDateTime desde) {
        return propietarios.listar().stream()
                .flatMap(p -> p.getTransitos().stream())
                .filter(t -> !t.getFechaHora().isBefore(desde))
                .sorted(Comparator.comparing(Transito::getFechaHora).reversed())
                .toList();
    }

    // ---------- Consultas y carga inicial ----------

    public LocalDateTime ahora() { return LocalDateTime.now(reloj); }
    public List<Propietario> getPropietarios() { return propietarios.listar(); }
    public List<EstadoPropietario> getEstados() { return propietarios.listarEstados(); }
    public List<Bonificacion> getBonificaciones() { return propietarios.listarBonificaciones(); }
    public List<Puesto> getPuestos() { return puestos.listar(); }
    public List<Vehiculo> getVehiculos() { return transitos.listarVehiculos(); }

    public void agregarAdministrador(Administrador administrador) { acceso.agregarAdministrador(administrador); }
    public void agregarEstado(EstadoPropietario estado) { propietarios.agregar(estado); }
    public void agregarBonificacion(Bonificacion bonificacion) { propietarios.agregar(bonificacion); }
    public void agregarPuesto(Puesto puesto) { puestos.agregar(puesto); }
    public void agregarVehiculo(Vehiculo vehiculo) throws PeajeException { transitos.agregar(vehiculo); }

    public void agregarPropietario(Propietario propietario) {
        propietarios.agregar(propietario);
        propietario.agregarObservador(this);
    }
}
