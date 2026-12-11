package ar.edu.utn.frba.ddsi.notificaciones.mappers;

import ar.edu.utn.frba.ddsi.notificaciones.dto.ContactoResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioResponse;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Destinatario;

public class DestinatarioMapper {
    public static DestinatarioResponse toResponse(Destinatario destinatario) {
        return new DestinatarioResponse(
                destinatario.getId(),
                destinatario.getContactos().stream().map(DestinatarioMapper::toResponse).toList(),
                toResponse(destinatario.getContactoPredeterminado())
        );
    }

    private static ContactoResponse toResponse(Contacto contacto) {
        return new ContactoResponse(
                contacto.getMedioNotificacion(),
                contacto.getIdentificador()
        );
    }
}
