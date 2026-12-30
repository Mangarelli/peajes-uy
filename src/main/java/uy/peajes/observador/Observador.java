package uy.peajes.observador;

public interface Observador {

    void actualizar(Evento evento, Observable origen);
}
