package uy.peajes.config;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import uy.peajes.modelo.Administrador;
import uy.peajes.modelo.Categoria;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.Propietario;
import uy.peajes.modelo.Puesto;
import uy.peajes.modelo.Tarifa;
import uy.peajes.modelo.Transito;
import uy.peajes.modelo.Vehiculo;
import uy.peajes.modelo.bonificacion.Bonificacion;
import uy.peajes.modelo.bonificacion.BonificacionExonerados;
import uy.peajes.modelo.bonificacion.BonificacionFrecuentes;
import uy.peajes.modelo.bonificacion.BonificacionTrabajadores;
import uy.peajes.modelo.estado.EstadoDeshabilitado;
import uy.peajes.modelo.estado.EstadoHabilitado;
import uy.peajes.modelo.estado.EstadoPenalizado;
import uy.peajes.modelo.estado.EstadoPropietario;
import uy.peajes.modelo.estado.EstadoSuspendido;
import uy.peajes.servicios.Fachada;

/** Datos de demostración. Personas, matrículas y tarifas son ficticias. */
@Component
public class DatosPrueba implements CommandLineRunner {

    private static final int DIAS_DE_HISTORIAL = 170;
    private static final int TRANSITOS_POR_VEHICULO = 16;

    private final Fachada fachada;
    private final PasswordEncoder encoder;

    private final EstadoPropietario habilitado = new EstadoHabilitado();
    private final EstadoPropietario deshabilitado = new EstadoDeshabilitado();
    private final EstadoPropietario suspendido = new EstadoSuspendido();
    private final EstadoPropietario penalizado = new EstadoPenalizado();
    private final Bonificacion exonerados = new BonificacionExonerados();
    private final Bonificacion frecuentes = new BonificacionFrecuentes();
    private final Bonificacion trabajadores = new BonificacionTrabajadores();
    private final Categoria moto = new Categoria("Moto");
    private final Categoria auto = new Categoria("Automóvil");
    private final Categoria camion = new Categoria("Camión");

    public DatosPrueba(Fachada fachada, PasswordEncoder encoder) {
        this.fachada = fachada;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) throws PeajeException {
        cargarCatalogos();
        cargarPuestos();
        cargarPropietarios();
        cargarHistorial();
    }

    private void cargarCatalogos() {
        List.of(habilitado, deshabilitado, suspendido, penalizado).forEach(fachada::agregarEstado);
        List.of(exonerados, frecuentes, trabajadores).forEach(fachada::agregarBonificacion);
        String hash = encoder.encode("admin.123");
        fachada.agregarAdministrador(new Administrador("12345678", hash, "Usuario Administrador"));
        fachada.agregarAdministrador(new Administrador("87654321", hash, "Administrador Secundario"));
    }

    private void cargarPuestos() {
        puesto("Carrasco", "Av. Italia 1234", 80, 120, 350);
        puesto("Pando", "Ruta Interbalnearia km 33", 70, 100, 300);
        puesto("Solís", "Ruta Interbalnearia km 81", 75, 110, 320);
        puesto("Santa Lucía", "Ruta 1 km 23", 70, 105, 310);
    }

    private void puesto(String nombre, String direccion, int paraMoto, int paraAuto, int paraCamion) {
        Puesto puesto = new Puesto(nombre, direccion);
        puesto.agregarTarifa(new Tarifa(moto, BigDecimal.valueOf(paraMoto)));
        puesto.agregarTarifa(new Tarifa(auto, BigDecimal.valueOf(paraAuto)));
        puesto.agregarTarifa(new Tarifa(camion, BigDecimal.valueOf(paraCamion)));
        fachada.agregarPuesto(puesto);
    }

    private void cargarPropietarios() throws PeajeException {
        String hash = encoder.encode("prop.123");
        Propietario usuario = propietario("23456789", hash, "Usuario Propietario", 2000, 500, habilitado);
        vehiculo("ABC1234", "Toyota Corolla", "Rojo", auto, usuario);
        vehiculo("BCD2345", "Honda Civic", "Gris", auto, usuario);
        bonificar(usuario, exonerados, 0);
        bonificar(usuario, trabajadores, 1);

        Propietario sosa = propietario("34567890", hash, "Valentina Sosa", 6500, 1000, habilitado);
        vehiculo("XYZ9876", "Volvo FH", "Blanco", camion, sosa);
        vehiculo("SBT4410", "Renault Kangoo", "Azul", auto, sosa);
        bonificar(sosa, frecuentes, 1);

        Propietario acosta = propietario("45678901", hash, "Bruno Acosta", 320, 400, habilitado);
        vehiculo("MOT5521", "Yamaha FZ", "Negro", moto, acosta);

        Propietario nunez = propietario("56789012", hash, "Camila Núñez", 1250, 300, suspendido);
        vehiculo("LAB7032", "Fiat Cronos", "Blanco", auto, nunez);
        bonificar(nunez, frecuentes, 3);

        Propietario silva = propietario("67890123", hash, "Rodrigo Silva", 2800, 500, penalizado);
        vehiculo("PAN6618", "Scania R450", "Verde", camion, silva);
        bonificar(silva, trabajadores, 2);

        Propietario ferreira = propietario("78901234", hash, "Elena Ferreira", 900, 300, deshabilitado);
        vehiculo("RIV2093", "Chevrolet Onix", "Plata", auto, ferreira);
    }

    private Propietario propietario(String cedula, String hash, String nombre, int saldo, int minimo, EstadoPropietario estado) {
        Propietario propietario = new Propietario(cedula, hash, nombre,
                BigDecimal.valueOf(saldo), BigDecimal.valueOf(minimo), estado);
        fachada.agregarPropietario(propietario);
        return propietario;
    }

    private void vehiculo(String matricula, String modelo, String color, Categoria categoria, Propietario dueno) throws PeajeException {
        fachada.agregarVehiculo(new Vehiculo(matricula, modelo, color, categoria, dueno));
    }

    private void bonificar(Propietario propietario, Bonificacion bonificacion, int puesto) throws PeajeException {
        propietario.asignarBonificacion(bonificacion, fachada.getPuestos().get(puesto),
                fachada.ahora().minusDays(DIAS_DE_HISTORIAL));
    }

    /** Semilla fija: los montos son los mismos en cada arranque, con fechas relativas a hoy. */
    private void cargarHistorial() throws PeajeException {
        Random azar = new Random(2025);
        LocalDateTime inicio = fachada.ahora().toLocalDate().atStartOfDay();
        for (Vehiculo vehiculo : fachada.getVehiculos()) {
            for (LocalDateTime fecha : fechasAlAzar(azar, inicio)) {
                Puesto puesto = fachada.getPuestos().get(azar.nextInt(fachada.getPuestos().size()));
                agregarHistorico(puesto, vehiculo, fecha);
                if (azar.nextInt(3) == 0) {
                    agregarHistorico(puesto, vehiculo, fecha.plusHours(3)); // vuelta en el mismo día
                }
            }
        }
    }

    private List<LocalDateTime> fechasAlAzar(Random azar, LocalDateTime inicio) {
        List<LocalDateTime> fechas = new ArrayList<>();
        for (int i = 0; i < TRANSITOS_POR_VEHICULO; i++) {
            fechas.add(inicio.minusDays(1 + azar.nextInt(DIAS_DE_HISTORIAL))
                    .withHour(6 + azar.nextInt(14)).withMinute(azar.nextInt(60)));
        }
        Collections.sort(fechas);
        return fechas;
    }

    private void agregarHistorico(Puesto puesto, Vehiculo vehiculo, LocalDateTime fecha) throws PeajeException {
        vehiculo.getPropietario().agregarTransitoHistorico(new Transito(puesto, vehiculo, fecha));
    }
}
