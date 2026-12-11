package ar.edu.utn.frba.ddsi.incentivos.services.outbox;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox.EventoOutbox;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.ReturnedMessage;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.util.Date;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

// publica un evento del outbox y espera la confirmacion de rabbit (publisher confirms).
// si no hay confirmacion, o el mensaje vuelve porque ninguna cola lo recibio, tira excepcion
// y el evento sigue pendiente: nunca se marca como enviado algo que rabbit no tiene
@Component
public class PublicadorOutbox {
    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKey;
    private final String origen;
    private final long timeoutConfirmacionMs;

    public PublicadorOutbox(
            RabbitTemplate rabbitTemplate,
            @Value("${donatrack.events.exchange:eventos}") String exchange,
            @Value("${donatrack.events.routing-keys.notificacion:incentivos.notificacion}") String routingKey,
            @Value("${spring.application.name:incentivos-service}") String origen,
            @Value("${donatrack.outbox.timeout-confirmacion-ms:5000}") long timeoutConfirmacionMs
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKey = routingKey;
        this.origen = origen;
        this.timeoutConfirmacionMs = timeoutConfirmacionMs;
    }

    public void publicar(EventoOutbox evento) {
        Message mensaje = MessageBuilder
                .withBody(evento.getPayload().getBytes(StandardCharsets.UTF_8))
                .setContentType(MessageProperties.CONTENT_TYPE_JSON)
                .setContentEncoding(StandardCharsets.UTF_8.name())
                // persistente: si rabbit se reinicia el mensaje sigue en la cola
                .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
                .setMessageId(evento.getEventoId())
                .setType(evento.getTipo().name())
                .setAppId(origen)
                .setTimestamp(Date.from(evento.getFechaCreacion().atZone(ZoneId.systemDefault()).toInstant()))
                .setHeader("agregado", evento.getAgregado())
                .build();

        CorrelationData correlacion = new CorrelationData(evento.getEventoId());
        rabbitTemplate.send(exchange, routingKey, mensaje, correlacion);

        CorrelationData.Confirm confirmacion = esperarConfirmacion(correlacion);
        // con mandatory, si no habia cola enlazada el mensaje vuelve antes de la confirmacion
        ReturnedMessage devuelto = correlacion.getReturned();
        if (devuelto != null)
            throw new PublicacionFallidaException("ninguna cola recibio el evento (" + devuelto.getReplyText()
                    + "): notificaciones todavia no declaro su cola?");
        if (!confirmacion.ack())
            throw new PublicacionFallidaException("rabbit rechazo el evento: " + confirmacion.reason());
    }

    private CorrelationData.Confirm esperarConfirmacion(CorrelationData correlacion) {
        try {
            return correlacion.getFuture().get(timeoutConfirmacionMs, TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            throw new PublicacionFallidaException("rabbit no confirmo el evento en " + timeoutConfirmacionMs + " ms", e);
        } catch (ExecutionException e) {
            throw new PublicacionFallidaException("fallo la confirmacion de rabbit: " + e.getCause(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new PublicacionFallidaException("se interrumpio la espera de la confirmacion", e);
        }
    }
}
