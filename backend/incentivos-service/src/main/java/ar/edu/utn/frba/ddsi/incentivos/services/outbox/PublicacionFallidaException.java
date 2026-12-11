package ar.edu.utn.frba.ddsi.incentivos.services.outbox;

// rabbit no confirmo el evento (no respondio, lo rechazo o no habia cola que lo recibiera)
public class PublicacionFallidaException extends RuntimeException {
    public PublicacionFallidaException(String message) {
        super(message);
    }

    public PublicacionFallidaException(String message, Throwable cause) {
        super(message, cause);
    }
}
