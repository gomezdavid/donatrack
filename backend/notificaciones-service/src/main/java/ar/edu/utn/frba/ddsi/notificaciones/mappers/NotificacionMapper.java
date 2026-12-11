package ar.edu.utn.frba.ddsi.notificaciones.mappers;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.Notificacion;

public class NotificacionMapper {
    public static NotificacionResponse toResponse(Notificacion notificacion) {
        Contacto contacto = notificacion.getDestinatario() != null
                ? notificacion.getDestinatario().getContactoPredeterminado()
                : null;
        return new NotificacionResponse(
                notificacion.getId(),
                contacto != null ? contacto.getMedioNotificacion() : null,
                contacto != null ? contacto.getIdentificador() : null,
                notificacion.getMensaje(),
                notificacion.getEstadoNotificacion(),
                notificacion.getFecha()
        );
    }
}
