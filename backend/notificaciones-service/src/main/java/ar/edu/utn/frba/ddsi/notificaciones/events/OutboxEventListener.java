package ar.edu.utn.frba.ddsi.notificaciones.events;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.notificaciones.services.EventoNotificacionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

// eventos que publican los outbox de donaciones e incentivos (altas de destinatarios y mensajes).
// a diferencia de LogisticaEventListener aca no se traga ningun error: si falla se reintenta
// (ver outboxListenerFactory en RabbitMQConfig) y si no hay caso el mensaje termina en la dlq
@Component
public class OutboxEventListener {

    private static final Logger log = LoggerFactory.getLogger(OutboxEventListener.class);

    private final EventoNotificacionService eventoService;

    public OutboxEventListener(EventoNotificacionService eventoService) {
        this.eventoService = eventoService;
    }

    // recibe el Message crudo: el payload se lee segun el "type", y el messageId es la clave para deduplicar
    @RabbitListener(queues = "${donatrack.events.queues.outbox}", containerFactory = "outboxListenerFactory")
    public void onEvento(Message message) {
        MessageProperties props = message.getMessageProperties();
        String eventoId = props.getMessageId();
        String tipo = props.getType();
        String origen = props.getAppId();
        String payload = new String(message.getBody(), StandardCharsets.UTF_8);

        log.info("Procesando evento {} {} de {}", tipo, eventoId, origen);
        try {
            eventoService.procesar(eventoId, tipo, origen, payload);
        } catch (RuntimeException e) {
            // cada intento fallido queda en el log, con la causa
            log.warn("Fallo el evento {} {} de {} ({}): {}", tipo, eventoId, origen,
                    esReintentable(e) ? "se reintenta" : "no se reintenta, va a la dlq", e.getMessage());
            throw e;
        }
    }

    // lo que no se arregla reintentando va directo a la dlq: datos invalidos o un evento mal armado.
    // el resto (destinatario que todavia no llego, base caida, etc.) se reintenta con espera
    public static boolean esReintentable(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof AmqpRejectAndDontRequeueException
                    || t instanceof MessageConversionException
                    || t instanceof BadRequestException
                    || t instanceof BusinessException)
                return false;
            if (t.getCause() == t) break;
        }
        return true;
    }
}
