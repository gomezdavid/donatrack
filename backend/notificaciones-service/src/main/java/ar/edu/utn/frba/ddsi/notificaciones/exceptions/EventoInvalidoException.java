package ar.edu.utn.frba.ddsi.notificaciones.exceptions;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;

// un evento que no tiene arreglo por mas que se reintente (tipo desconocido, json roto, datos
// obligatorios en null): va directo a la dlq sin pasar por los reintentos
public class EventoInvalidoException extends AmqpRejectAndDontRequeueException {
    public EventoInvalidoException(String message) {
        super(message);
    }

    public EventoInvalidoException(String message, Throwable cause) {
        super(message, cause);
    }
}
