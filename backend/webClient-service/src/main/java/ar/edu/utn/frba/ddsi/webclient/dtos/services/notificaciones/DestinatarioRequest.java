package ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones;

import java.util.List;

public record DestinatarioRequest(
        Long usuarioId,
        List<ContactoRequest> contactos,
        ContactoRequest contactoPredeterminado
) {
}
