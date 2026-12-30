package uy.peajes.servicios;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.springframework.stereotype.Component;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.Puesto;

@Component
public class SistemaPuestos {

    private final List<Puesto> puestos = new ArrayList<>();

    void agregar(Puesto puesto) {
        puestos.add(puesto);
    }

    List<Puesto> listar() {
        return Collections.unmodifiableList(puestos);
    }

    Puesto buscar(String nombre) throws PeajeException {
        if (nombre == null || nombre.isBlank()) {
            throw new PeajeException(PeajeException.Tipo.DATOS_INVALIDOS, "Debe especificar un puesto");
        }
        return puestos.stream()
                .filter(p -> p.getNombre().equalsIgnoreCase(nombre))
                .findFirst()
                .orElseThrow(() -> new PeajeException(PeajeException.Tipo.NO_ENCONTRADO, "No existe el puesto"));
    }
}
