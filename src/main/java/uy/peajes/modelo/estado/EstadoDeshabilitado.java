package uy.peajes.modelo.estado;

import uy.peajes.modelo.PeajeException;

public class EstadoDeshabilitado extends EstadoPropietario {

    public EstadoDeshabilitado() {
        super("Deshabilitado", "No puede ingresar, transitar ni recibir bonificaciones.");
    }

    @Override
    public void validarIngreso() throws PeajeException {
        throw new PeajeException(PeajeException.Tipo.NO_PERMITIDO,
                "Usuario deshabilitado, no puede ingresar al sistema");
    }

    @Override
    public void validarTransito() throws PeajeException {
        throw new PeajeException("El propietario del vehículo está deshabilitado, no puede realizar tránsitos");
    }

    @Override
    public void validarAsignacionDeBonificacion() throws PeajeException {
        throw new PeajeException("El propietario está deshabilitado. No se pueden asignar bonificaciones");
    }
}
