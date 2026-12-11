package ar.edu.utn.frba.ddsi.webclient.exceptions;

public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) {
        super(message);
    }
}
