package ar.edu.utn.frba.ddsi.notificaciones.controllers.advice;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import ar.edu.utn.frba.ddsi.notificaciones.dto.err.ErrorResponse;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException exception){
        return build(HttpStatus.NOT_FOUND, "not found", exception.getMessage());
    }

    @ExceptionHandler({BadRequestException.class, BusinessException.class, IllegalArgumentException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, "bad_request", ex.getMessage());
    }

    // lo tira @PreAuthorize cuando el rol no alcanza: sin esto caia en el 500 de abajo
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "access_denied", ex.getMessage());
    }

    // body ausente o JSON invalido (por ejemplo con comentarios): es un 400, no un 500
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleBodyInvalido(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "bad_request", "el body falta o no es un JSON valido");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", ex.getMessage());
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String error, String message){
        return ResponseEntity.status(status).body(new ErrorResponse(error, message, Instant.now()));
    }
}
