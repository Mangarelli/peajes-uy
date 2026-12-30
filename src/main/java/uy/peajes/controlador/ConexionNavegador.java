package uy.peajes.controlador;

import java.io.IOException;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import uy.peajes.observador.Evento;
import uy.peajes.observador.Observable;
import uy.peajes.observador.Observador;

/**
 * Une el patrón Observador con el navegador: cada cambio del modelo se envía por Server-Sent Events.
 * Solo viaja el tipo de evento; la vista pide los datos por la API, que vuelve a controlar la sesión.
 */
class ConexionNavegador implements Observador {

    private static final long DURACION_MS = 30 * 60 * 1000L;

    private final SseEmitter canal = new SseEmitter(DURACION_MS);
    private final Observable origen;

    private ConexionNavegador(Observable origen) {
        this.origen = origen;
    }

    static SseEmitter abrir(Observable origen) {
        ConexionNavegador conexion = new ConexionNavegador(origen);
        conexion.canal.onCompletion(conexion::desconectar);
        conexion.canal.onError(e -> conexion.desconectar());
        conexion.canal.onTimeout(conexion.canal::complete);
        origen.agregarObservador(conexion);
        conexion.enviar("conectado", "ok");
        return conexion.canal;
    }

    @Override
    public void actualizar(Evento evento, Observable origen) {
        enviar("cambio", evento.name());
    }

    private void enviar(String nombre, String dato) {
        try {
            canal.send(SseEmitter.event().name(nombre).data(dato));
        } catch (IOException | IllegalStateException e) {
            desconectar(); // el navegador cerró la pestaña
        }
    }

    private void desconectar() {
        origen.quitarObservador(this);
    }
}
