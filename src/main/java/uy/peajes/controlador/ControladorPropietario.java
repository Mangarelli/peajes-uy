package uy.peajes.controlador;

import java.math.BigDecimal;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import uy.peajes.dto.TableroDto;
import uy.peajes.modelo.PeajeException;
import uy.peajes.servicios.Fachada;

@RestController
@RequestMapping("/api/propietario")
public class ControladorPropietario {

    public record RecargaDto(BigDecimal monto) { }

    private final Fachada fachada;

    public ControladorPropietario(Fachada fachada) {
        this.fachada = fachada;
    }

    @GetMapping("/tablero")
    public TableroDto tablero(@SessionAttribute(InterceptorSesion.PROPIETARIO) String cedula) throws PeajeException {
        return TableroDto.de(fachada.buscarPropietario(cedula), fachada.ahora().toLocalDate());
    }

    @PostMapping("/recargas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recargar(@SessionAttribute(InterceptorSesion.PROPIETARIO) String cedula,
                         @RequestBody RecargaDto recarga) throws PeajeException {
        fachada.recargar(cedula, recarga.monto());
    }

    @DeleteMapping("/notificaciones")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void borrarNotificaciones(@SessionAttribute(InterceptorSesion.PROPIETARIO) String cedula) throws PeajeException {
        fachada.borrarNotificaciones(cedula);
    }

    @GetMapping(path = "/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos(@SessionAttribute(InterceptorSesion.PROPIETARIO) String cedula) throws PeajeException {
        return ConexionNavegador.abrir(fachada.buscarPropietario(cedula));
    }
}
