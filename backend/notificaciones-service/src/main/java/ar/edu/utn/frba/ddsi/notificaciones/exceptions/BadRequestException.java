package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}

