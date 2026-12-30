package uy.peajes.controlador;

import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import uy.peajes.modelo.PeajeException;

@RestControllerAdvice
public class ManejadorErrores {

    public record ErrorDto(String mensaje) { }

    @ExceptionHandler
    public ResponseEntity<ErrorDto> manejar(PeajeException e) {
        HttpStatus estado = switch (e.getTipo()) {
            case DATOS_INVALIDOS -> HttpStatus.BAD_REQUEST;
            case NO_AUTENTICADO -> HttpStatus.UNAUTHORIZED;
            case NO_PERMITIDO -> HttpStatus.FORBIDDEN;
            case NO_ENCONTRADO -> HttpStatus.NOT_FOUND;
            case REGLA_DE_NEGOCIO -> HttpStatus.CONFLICT;
        };
        return ResponseEntity.status(estado).contentType(MediaType.APPLICATION_JSON).body(new ErrorDto(e.getMessage()));
    }

    @ExceptionHandler
    public ResponseEntity<ErrorDto> manejar(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErrorDto("Los datos enviados no son válidos"));
    }

    /** El navegador cerró la conexión de eventos: ya no hay a quién responderle. */
    @ExceptionHandler
    public void manejar(IOException e) { }
}
