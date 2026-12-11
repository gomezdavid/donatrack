package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.clients;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.ContactoDTO;

import java.util.List;

public record NewDestinatarioRequest(
        Long usuarioId,
        List<ContactoDTO> contactos,
        ContactoDTO contactoPredeterminado
) {}
