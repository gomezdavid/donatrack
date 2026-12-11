package ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones;

import java.time.LocalDateTime;

public record NotificacionResponse(
        Long id,
        MedioNotificacion medio,
        String destinatario,
        String mensaje,
        String estado,
        LocalDateTime fecha
) {
}
