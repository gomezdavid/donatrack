package ar.edu.utn.frba.ddsi.notificaciones.dto;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.EstadoNotificacion;

import java.time.LocalDateTime;

public record NotificacionResponse(
        Long id,
        MedioNotificacion medio,
        String destinatario,
        String mensaje,
        EstadoNotificacion estado,
        LocalDateTime fecha
) {}
