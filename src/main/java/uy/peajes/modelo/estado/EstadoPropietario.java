package uy.peajes.modelo.estado;

import uy.peajes.modelo.PeajeException;

/**
 * Qué puede hacer un propietario según su situación (patrón State).
 * Por defecto todo está permitido: cada estado redefine solamente lo que restringe.
 */
public abstract class EstadoPropietario {

    private final String nombre;
    private final String descripcion;

    protected EstadoPropietario(String nombre, String descripcion) {
        this.nombre = nombre;
        this.descripcion = descripcion;
    }

    public void validarIngreso() throws PeajeException { }

    public void validarTransito() throws PeajeException { }

    public void validarAsignacionDeBonificacion() throws PeajeException { }

    public boolean aplicaBonificaciones() { return true; }

    public boolean recibeNotificaciones() { return true; }

    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
}
