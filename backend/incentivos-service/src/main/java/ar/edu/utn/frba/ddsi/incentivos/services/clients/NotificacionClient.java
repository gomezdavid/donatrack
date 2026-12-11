package ar.edu.utn.frba.ddsi.incentivos.services.clients;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.incentivos.services.outbox.OutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

// para avisarle al servicio de notificaciones que mande algo. antes era un post http que si
// fallaba solo imprimia el error: ahora el aviso queda en el outbox en la misma transaccion que
// la mision o la categoria ganada, y el relay lo publica en rabbit (documentacion/outbox.md)
@Component
@RequiredArgsConstructor
public class NotificacionClient {
    private final OutboxService outbox;

    // mismo formato que el NotificacionRequest de notificaciones
    public record MensajeRequest(Long destinatarioId, String mensaje, String asunto) {}

    // el asunto es el titulo del mail; por sms y whatsapp solo viaja el mensaje
    public void enviar(Long id, String asunto, String mensaje) {
        outbox.registrar(TipoEventoOutbox.NOTIFICACION_SOLICITADA, id, new MensajeRequest(id, mensaje, asunto));
    }
}
