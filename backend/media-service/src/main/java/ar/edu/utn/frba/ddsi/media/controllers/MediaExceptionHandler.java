package ar.edu.utn.frba.ddsi.media.controllers;

import io.minio.errors.ErrorResponseException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class MediaExceptionHandler {
    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ErrorResponse> badRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(new ErrorResponse(e.getMessage()));
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponse> internal(Exception e) {
        if (e instanceof ErrorResponseException minioError && "NoSuchKey".equals(minioError.errorResponse().code()))
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(new ErrorResponse("Imagen no encontrada"));
        if (e instanceof ResponseStatusException status) {
            return ResponseEntity.status(status.getStatusCode()).body(new ErrorResponse("Acceso no autorizado"));
        }
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(new ErrorResponse("No se pudo procesar el archivo"));
    }

    record ErrorResponse(String message) {}
}
