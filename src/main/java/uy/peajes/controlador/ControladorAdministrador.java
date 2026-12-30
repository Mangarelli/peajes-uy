package uy.peajes.controlador;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.SessionAttribute;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import uy.peajes.dto.CatalogoDto;
import uy.peajes.dto.PropietarioDto;
import uy.peajes.dto.ResumenDto;
import uy.peajes.dto.TransitoDto;
import uy.peajes.modelo.PeajeException;
import uy.peajes.servicios.Fachada;

@RestController
@RequestMapping("/api/admin")
public class ControladorAdministrador {

    public record NuevoTransitoDto(String puesto, String matricula, LocalDateTime fecha) { }
    public record NuevaBonificacionDto(String bonificacion, String puesto) { }
    public record NuevoEstadoDto(String estado) { }
    public record ResultadoTransitoDto(TransitoDto transito, PropietarioDto propietario) { }

    private final Fachada fachada;

    public ControladorAdministrador(Fachada fachada) {
        this.fachada = fachada;
    }

    @GetMapping("/catalogo")
    public CatalogoDto catalogo(@SessionAttribute(InterceptorSesion.ADMINISTRADOR) String cedula) {
        return CatalogoDto.de(fachada, fachada.buscarAdministrador(cedula));
    }

    @GetMapping("/resumen")
    public ResumenDto resumen(@RequestParam(defaultValue = "30") int dias) {
        int periodo = Math.max(1, Math.min(dias, 365));
        LocalDateTime desde = fachada.ahora().toLocalDate().minusDays(periodo - 1L).atStartOfDay();
        return ResumenDto.de(fachada, fachada.getTransitosDesde(desde));
    }

    // ---------- Emular tránsito ----------

    @PostMapping("/transitos")
    @ResponseStatus(HttpStatus.CREATED)
    public ResultadoTransitoDto registrarTransito(@RequestBody NuevoTransitoDto datos) throws PeajeException {
        var transito = fachada.registrarTransito(datos.puesto(), datos.matricula(), datos.fecha());
        return new ResultadoTransitoDto(TransitoDto.de(transito), PropietarioDto.de(transito.getPropietario()));
    }

    // ---------- Propietarios ----------

    @GetMapping("/propietarios")
    public List<PropietarioDto> propietarios() {
        return fachada.getPropietarios().stream().map(PropietarioDto::de).toList();
    }

    @GetMapping("/propietarios/{cedula}")
    public PropietarioDto propietario(@PathVariable String cedula) throws PeajeException {
        return PropietarioDto.de(fachada.buscarPropietario(cedula));
    }

    @PutMapping("/propietarios/{cedula}/estado")
    public PropietarioDto cambiarEstado(@PathVariable String cedula, @RequestBody NuevoEstadoDto datos) throws PeajeException {
        return PropietarioDto.de(fachada.cambiarEstado(cedula, datos.estado()));
    }

    @PostMapping("/propietarios/{cedula}/bonificaciones")
    @ResponseStatus(HttpStatus.CREATED)
    public PropietarioDto asignarBonificacion(@PathVariable String cedula,
                                              @RequestBody NuevaBonificacionDto datos) throws PeajeException {
        return PropietarioDto.de(fachada.asignarBonificacion(cedula, datos.bonificacion(), datos.puesto()));
    }

    @DeleteMapping("/propietarios/{cedula}/bonificaciones")
    public PropietarioDto quitarBonificacion(@PathVariable String cedula, @RequestParam String puesto) throws PeajeException {
        return PropietarioDto.de(fachada.quitarBonificacion(cedula, puesto));
    }

    @GetMapping(path = "/eventos", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter eventos() {
        return ConexionNavegador.abrir(fachada);
    }
}
