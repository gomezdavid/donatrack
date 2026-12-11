package ar.edu.utn.frba.ddsi.donaciones.controllers.advice;


import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.converter.HttpMessageNotReadableException;
import ar.edu.utn.frba.ddsi.donaciones.dto.err.ErrorResponse;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.commons.exceptions.UnauthorizedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import org.springframework.security.access.AccessDeniedException;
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

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ErrorResponse> handleUnauthorized(UnauthorizedException ex) {
        return build(HttpStatus.UNAUTHORIZED, "unauthorized", ex.getMessage());
    }
    // el de spring security, que es el que tira @PreAuthorize cuando el rol no alcanza
    // (antes estaba importado el de java.nio y todo terminaba en el 500 de abajo)
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "acces denied", ex.getMessage());
    }

    // body ausente o JSON invalido (por ejemplo con comentarios): es un 400, no un 500
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleBodyInvalido(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "bad_request", "el body falta o no es un JSON valido");
    }

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex, HttpServletRequest request) {
        log.error("Error inesperado en {} {}", request.getMethod(), request.getRequestURI(), ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "internal_error", ex.getMessage());
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String error, String message){
        return ResponseEntity.status(status).body(new ErrorResponse(error, message, Instant.now()));
    }
}
