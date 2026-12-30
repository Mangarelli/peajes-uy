package uy.peajes.modelo;

import java.time.LocalDateTime;

public class Notificacion {

    private final LocalDateTime fechaHora;
    private final String mensaje;

    public Notificacion(LocalDateTime fechaHora, String mensaje) {
        this.fechaHora = fechaHora;
        this.mensaje = mensaje;
    }

    public LocalDateTime getFechaHora() { return fechaHora; }
    public String getMensaje() { return mensaje; }
}
