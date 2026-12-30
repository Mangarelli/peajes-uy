package uy.peajes.controlador;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import uy.peajes.modelo.PeajeException;
import uy.peajes.modelo.Usuario;
import uy.peajes.servicios.Fachada;

@RestController
@RequestMapping("/api/acceso")
public class ControladorAcceso {

    public record CredencialesDto(String cedula, String password) { }

    private final Fachada fachada;

    public ControladorAcceso(Fachada fachada) {
        this.fachada = fachada;
    }

    @PostMapping("/propietario")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ingresarPropietario(@RequestBody CredencialesDto datos, HttpServletRequest pedido) throws PeajeException {
        iniciarSesion(pedido, InterceptorSesion.PROPIETARIO, fachada.ingresarPropietario(datos.cedula(), datos.password()));
    }

    @PostMapping("/administrador")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void ingresarAdministrador(@RequestBody CredencialesDto datos, HttpServletRequest pedido) throws PeajeException {
        Usuario administrador = fachada.ingresarAdministrador(datos.cedula(), datos.password());
        if (administrador.getCedula().equals(pedido.getSession().getAttribute(InterceptorSesion.ADMINISTRADOR))) {
            throw new PeajeException("Ud. ya está logueado");
        }
        iniciarSesion(pedido, InterceptorSesion.ADMINISTRADOR, administrador);
    }

    @PostMapping("/propietario/salir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salirPropietario(HttpSession sesion) {
        sesion.removeAttribute(InterceptorSesion.PROPIETARIO);
    }

    @PostMapping("/administrador/salir")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void salirAdministrador(HttpSession sesion) {
        sesion.removeAttribute(InterceptorSesion.ADMINISTRADOR);
    }

    /** Cada rol usa su propio atributo: se puede tener abierto un panel de cada uno en el mismo navegador. */
    private void iniciarSesion(HttpServletRequest pedido, String rol, Usuario usuario) {
        pedido.getSession();
        pedido.changeSessionId(); // evita la fijación de sesión
        pedido.getSession().setAttribute(rol, usuario.getCedula());
    }
}
