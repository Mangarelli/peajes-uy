package uy.peajes.modelo.estado;

import uy.peajes.modelo.PeajeException;

public class EstadoSuspendido extends EstadoPropietario {

    public EstadoSuspendido() {
        super("Suspendido", "Puede ingresar, pero no realizar tránsitos.");
    }

    @Override
    public void validarTransito() throws PeajeException {
        throw new PeajeException("El propietario del vehículo está suspendido, no puede realizar tránsitos");
    }
}
