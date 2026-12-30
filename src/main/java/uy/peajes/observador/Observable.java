package uy.peajes.observador;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Los observadores se agregan y quitan desde distintos hilos (uno por conexión), de ahí la lista concurrente. */
public abstract class Observable {

    private final List<Observador> observadores = new CopyOnWriteArrayList<>();

    public void agregarObservador(Observador observador) {
        if (!observadores.contains(observador)) {
            observadores.add(observador);
        }
    }

    public void quitarObservador(Observador observador) {
        observadores.remove(observador);
    }

    protected void avisar(Evento evento) {
        observadores.forEach(o -> o.actualizar(evento, this));
    }
}
