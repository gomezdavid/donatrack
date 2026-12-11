package ar.edu.utn.frba.ddsi.notificaciones.dto;

import java.util.List;

public record DestinatarioResponse (
        Long id,
        List<ContactoResponse>contactos,
        ContactoResponse contactoPredeterminado
){}
