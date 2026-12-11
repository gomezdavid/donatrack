package ar.edu.utn.frba.ddsi.notificaciones.dto;

import java.util.List;

public record DestinatarioRequest (
        Long usuarioId,
        List<ContactoRequest> contactos,
        ContactoRequest contactoPredeterminado
){}
