package uy.peajes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import uy.peajes.modelo.Categoria;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.Propietario;
import uy.peajes.modelo.Puesto;
import uy.peajes.modelo.Tarifa;
import uy.peajes.modelo.Transito;
import uy.peajes.modelo.Vehiculo;
import uy.peajes.modelo.bonificacion.BonificacionExonerados;
import uy.peajes.modelo.bonificacion.BonificacionFrecuentes;
import uy.peajes.modelo.bonificacion.BonificacionTrabajadores;
import uy.peajes.modelo.estado.EstadoDeshabilitado;
import uy.peajes.modelo.estado.EstadoHabilitado;
import uy.peajes.modelo.estado.EstadoPenalizado;
import uy.peajes.modelo.estado.EstadoSuspendido;

class ModeloTest {

    private static final LocalDateTime LUNES = LocalDateTime.of(2025, 11, 17, 9, 0);
    private static final LocalDateTime VIERNES = LUNES.plusDays(4);
    private static final LocalDateTime SABADO = LUNES.plusDays(5);

    private final Categoria auto = new Categoria("Automóvil");
    private final Puesto pando = new Puesto("Pando", "km 33");
    private Propietario propietario;
    private Vehiculo vehiculo;

    @BeforeEach
    void preparar() {
        pando.agregarTarifa(new Tarifa(auto, new BigDecimal("100")));
        propietario = new Propietario("1", "", "Ana", new BigDecimal("1000"), new BigDecimal("500"), new EstadoHabilitado());
        vehiculo = new Vehiculo("ABC1234", "Corolla", "Rojo", auto, propietario);
    }

    private Transito pasar(LocalDateTime fecha) throws PeajeException {
        Transito transito = new Transito(pando, vehiculo, fecha);
        propietario.registrarTransito(transito, fecha);
        return transito;
    }

    @Test
    void sinBonificacionPagaLaTarifaCompleta() throws PeajeException {
        assertThat(pasar(LUNES).getMontoPagado()).isEqualByComparingTo("100");
        assertThat(propietario.getSaldo()).isEqualByComparingTo("900");
    }

    @Test
    void exoneradoNoPaga() throws PeajeException {
        propietario.asignarBonificacion(new BonificacionExonerados(), pando, LUNES);
        assertThat(pasar(LUNES).getMontoPagado()).isEqualByComparingTo("0");
    }

    @Test
    void frecuenteTieneDescuentoDesdeElSegundoTransitoDelDia() throws PeajeException {
        propietario.asignarBonificacion(new BonificacionFrecuentes(), pando, LUNES);
        assertThat(pasar(LUNES).getMontoPagado()).isEqualByComparingTo("100");
        assertThat(pasar(LUNES.plusHours(2)).getMontoPagado()).isEqualByComparingTo("50");
        assertThat(pasar(LUNES.plusDays(1)).getMontoPagado()).isEqualByComparingTo("100");
    }

    @Test
    void frecuenteCuentaCadaVehiculoPorSeparado() throws PeajeException {
        propietario.asignarBonificacion(new BonificacionFrecuentes(), pando, LUNES);
        pasar(LUNES);
        Vehiculo otro = new Vehiculo("BCD2345", "Civic", "Gris", auto, propietario);
        assertThat(new Transito(pando, otro, LUNES.plusHours(1)).getMontoPagado()).isEqualByComparingTo("100");
    }

    @Test
    void trabajadorTieneDescuentoSoloEnDiasDeSemana() throws PeajeException {
        propietario.asignarBonificacion(new BonificacionTrabajadores(), pando, LUNES);
        assertThat(pasar(LUNES).getMontoPagado()).isEqualByComparingTo("20");
        assertThat(pasar(VIERNES).getMontoPagado()).isEqualByComparingTo("20");
        Transito sabado = pasar(SABADO);
        assertThat(sabado.getMontoPagado()).isEqualByComparingTo("100");
        assertThat(sabado.getBonificacion()).isNull();
    }

    @Test
    void unaSolaBonificacionPorPuesto() throws PeajeException {
        propietario.asignarBonificacion(new BonificacionTrabajadores(), pando, LUNES);
        assertThatThrownBy(() -> propietario.asignarBonificacion(new BonificacionExonerados(), pando, LUNES))
                .hasMessage("Ya tiene una bonificación asignada para ese puesto");
    }

    @Test
    void sinSaldoSuficienteNoSeRegistraNada() throws PeajeException {
        for (int i = 0; i < 10; i++) {
            pasar(LUNES.plusDays(i));
        }
        assertThatThrownBy(() -> pasar(LUNES.plusDays(10))).hasMessage("Saldo insuficiente: $ 0");
        assertThat(propietario.getTransitos()).hasSize(10);
    }

    @Test
    void avisaUnaSolaVezPorTransitoCuandoElSaldoQuedaBajo() throws PeajeException {
        for (int i = 0; i < 5; i++) {
            pasar(LUNES.plusDays(i));
        }
        assertThat(propietario.getNotificaciones()).as("saldo igual al mínimo no alerta").hasSize(5);
        pasar(LUNES.plusDays(5));
        assertThat(propietario.getNotificaciones()).hasSize(7);
    }

    @Test
    void suspendidoYDeshabilitadoNoTransitan() throws PeajeException {
        propietario.cambiarEstado(new EstadoSuspendido(), LUNES);
        assertThatThrownBy(() -> pasar(LUNES)).hasMessageContaining("está suspendido");
        propietario.cambiarEstado(new EstadoDeshabilitado(), LUNES);
        assertThatThrownBy(() -> pasar(LUNES)).hasMessageContaining("está deshabilitado");
        assertThat(propietario.getSaldo()).isEqualByComparingTo("1000");
    }

    @Test
    void penalizadoPagaCompletoYSoloRecibeElAvisoDeCambioDeEstado() throws PeajeException {
        propietario.asignarBonificacion(new BonificacionExonerados(), pando, LUNES);
        propietario.cambiarEstado(new EstadoPenalizado(), LUNES);
        assertThat(pasar(LUNES).getMontoPagado()).isEqualByComparingTo("100");
        assertThat(propietario.getNotificaciones()).hasSize(1);
    }
}
