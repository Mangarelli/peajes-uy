package uy.peajes.servicios;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Component;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.PeajeException.Tipo;
import uy.peajes.modelo.Puesto;
import uy.peajes.modelo.Transito;
import uy.peajes.modelo.Vehiculo;

@Component
public class SistemaTransitos {

    private final List<Vehiculo> vehiculos = new ArrayList<>();

    /** Un vehículo no puede estar registrado dos veces, ni siquiera por dueños distintos. */
    void agregar(Vehiculo vehiculo) throws PeajeException {
        if (buscarONull(vehiculo.getMatricula()) != null) {
            throw new PeajeException("La matrícula ya está registrada");
        }
        vehiculos.add(vehiculo);
        vehiculo.getPropietario().agregarVehiculo(vehiculo);
    }

    List<Vehiculo> listarVehiculos() {
        return Collections.unmodifiableList(vehiculos);
    }

    Transito registrar(Puesto puesto, String matricula, LocalDateTime fecha, LocalDateTime ahora) throws PeajeException {
        Vehiculo vehiculo = buscar(matricula);
        if (fecha == null) {
            throw new PeajeException(Tipo.DATOS_INVALIDOS, "Debe especificar la fecha y hora del tránsito");
        }
        if (fecha.isAfter(ahora)) {
            throw new PeajeException(Tipo.DATOS_INVALIDOS, "La fecha del tránsito no puede ser futura");
        }
        Transito transito = new Transito(puesto, vehiculo, fecha);
        vehiculo.getPropietario().registrarTransito(transito, ahora);
        return transito;
    }

    private Vehiculo buscar(String matricula) throws PeajeException {
        Vehiculo vehiculo = matricula == null ? null : buscarONull(matricula.replaceAll("\\s", ""));
        if (vehiculo == null) {
            throw new PeajeException(Tipo.NO_ENCONTRADO, "No existe el vehículo");
        }
        return vehiculo;
    }

    private Vehiculo buscarONull(String matricula) {
        return vehiculos.stream().filter(v -> v.getMatricula().equalsIgnoreCase(matricula)).findFirst().orElse(null);
    }
}
