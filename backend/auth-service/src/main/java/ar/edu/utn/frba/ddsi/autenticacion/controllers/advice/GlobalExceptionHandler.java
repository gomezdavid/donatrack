package ar.edu.utn.frba.ddsi.autenticacion.controllers.advice;


import ar.edu.utn.frba.ddsi.autenticacion.dto.ErrorResponse;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.commons.exceptions.UnauthorizedException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException exception){
        return build(HttpStatus.NOT_FOUND, "not found", exception.getMessage());
    }

    @ExceptionHandler({BadRequestException.class, BusinessException.class, IllegalArgumentException.class})
    public ResponseEntity<ErrorResponse> handleBadRequest(RuntimeException ex) {
        return build(HttpStatus.BAD_REQUEST, "bad_request", ex.getMessage());
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException ex) {
        return build(HttpStatus.UNAUTHORIZED, "unauthorized", ex.getMessage());
    }

    // el detalle de un error inesperado (sql, stacktrace, urls internas) queda en el log, no en la respuesta
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Error inesperado en auth", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", "Ocurrió un error inesperado");
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String error, String message){
        return ResponseEntity.status(status).body(new ErrorResponse(error, message, Instant.now()));
    }
}
