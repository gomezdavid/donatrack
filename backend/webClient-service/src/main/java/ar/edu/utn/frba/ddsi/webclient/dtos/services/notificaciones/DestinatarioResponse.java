package ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones;

import java.util.List;

public record DestinatarioResponse(
        Long id,
        List<ContactoResponse> contactos,
        ContactoResponse contactoPredeterminado
) {
}
