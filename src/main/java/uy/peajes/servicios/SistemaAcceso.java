package uy.peajes.servicios;

import java.util.ArrayList;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import uy.peajes.modelo.Administrador;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.Propietario;
import uy.peajes.modelo.Usuario;

@Component
public class SistemaAcceso {

    private final List<Administrador> administradores = new ArrayList<>();
    private final PasswordEncoder encoder;

    public SistemaAcceso(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    void agregarAdministrador(Administrador administrador) {
        administradores.add(administrador);
    }

    Administrador ingresarAdministrador(String cedula, String password) throws PeajeException {
        Administrador administrador = buscarAdministrador(cedula);
        validarCredenciales(administrador, password);
        return administrador;
    }

    void validarIngreso(Propietario propietario, String password) throws PeajeException {
        validarCredenciales(propietario, password);
        propietario.getEstado().validarIngreso();
    }

    Administrador buscarAdministrador(String cedula) {
        return administradores.stream().filter(a -> a.getCedula().equals(cedula)).findFirst().orElse(null);
    }

    /** El mismo mensaje para cédula y contraseña, para no revelar qué usuarios existen. */
    private void validarCredenciales(Usuario usuario, String password) throws PeajeException {
        if (usuario == null || password == null || !encoder.matches(password, usuario.getHashPassword())) {
            throw new PeajeException(PeajeException.Tipo.NO_AUTENTICADO, "Acceso denegado");
        }
    }
}
