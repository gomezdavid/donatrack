package ar.edu.utn.frba.ddsi.donaciones.dto.clients;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;

import java.util.List;

public record NewDestinatarioRequest(
        Long usuarioId,
        List<ContactoDTO> contactos,
        ContactoDTO contactoPredeterminado
) {}
