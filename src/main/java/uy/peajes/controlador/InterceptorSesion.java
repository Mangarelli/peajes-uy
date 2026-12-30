package uy.peajes.controlador;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import uy.peajes.modelo.PeajeException;
import uy.peajes.servicios.Fachada;

/** Exige sesión en la API. Si un propietario es deshabilitado mientras navega, pierde el acceso al instante. */
@Component
public class InterceptorSesion implements HandlerInterceptor {

    static final String PROPIETARIO = "propietario";
    static final String ADMINISTRADOR = "administrador";

    private final Fachada fachada;

    public InterceptorSesion(Fachada fachada) {
        this.fachada = fachada;
    }

    @Override
    public boolean preHandle(HttpServletRequest pedido, HttpServletResponse respuesta, Object handler) throws PeajeException {
        boolean esAdmin = pedido.getRequestURI().startsWith(pedido.getContextPath() + "/api/admin/");
        HttpSession sesion = pedido.getSession(false);
        String cedula = sesion == null ? null : (String) sesion.getAttribute(esAdmin ? ADMINISTRADOR : PROPIETARIO);
        if (cedula == null) {
            throw new PeajeException(PeajeException.Tipo.NO_AUTENTICADO, "Tu sesión terminó. Volvé a ingresar");
        }
        if (!esAdmin) {
            fachada.buscarPropietario(cedula).getEstado().validarIngreso();
        }
        return true;
    }
}
