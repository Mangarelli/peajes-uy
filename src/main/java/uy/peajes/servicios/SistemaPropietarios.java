package uy.peajes.servicios;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Component;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.PeajeException.Tipo;
import uy.peajes.modelo.Propietario;
import uy.peajes.modelo.bonificacion.Bonificacion;
import uy.peajes.modelo.estado.EstadoPropietario;

/** Propietarios y los catálogos que los afectan: estados y bonificaciones. */
@Component
public class SistemaPropietarios {

    private final List<Propietario> propietarios = new ArrayList<>();
    private final List<EstadoPropietario> estados = new ArrayList<>();
    private final List<Bonificacion> bonificaciones = new ArrayList<>();

    void agregar(Propietario propietario) { propietarios.add(propietario); }
    void agregar(EstadoPropietario estado) { estados.add(estado); }
    void agregar(Bonificacion bonificacion) { bonificaciones.add(bonificacion); }

    List<Propietario> listar() { return Collections.unmodifiableList(propietarios); }
    List<EstadoPropietario> listarEstados() { return Collections.unmodifiableList(estados); }
    List<Bonificacion> listarBonificaciones() { return Collections.unmodifiableList(bonificaciones); }

    Propietario buscarONull(String cedula) {
        return propietarios.stream().filter(p -> p.getCedula().equals(cedula)).findFirst().orElse(null);
    }

    Propietario buscar(String cedula) throws PeajeException {
        Propietario propietario = buscarONull(cedula);
        if (propietario == null) {
            throw new PeajeException(Tipo.NO_ENCONTRADO, "No existe el propietario");
        }
        return propietario;
    }

    EstadoPropietario buscarEstado(String nombre) throws PeajeException {
        return estados.stream().filter(e -> e.getNombre().equalsIgnoreCase(nombre)).findFirst()
                .orElseThrow(() -> new PeajeException(Tipo.DATOS_INVALIDOS, "Debe especificar un estado válido"));
    }

    Bonificacion buscarBonificacion(String nombre) throws PeajeException {
        return bonificaciones.stream().filter(b -> b.getNombre().equalsIgnoreCase(nombre)).findFirst()
                .orElseThrow(() -> new PeajeException(Tipo.DATOS_INVALIDOS, "Debe especificar una bonificación"));
    }
}
