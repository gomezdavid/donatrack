package ar.edu.utn.frba.ddsi.donaciones.dto.usuario;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.TipoContacto;

public record ContactoDTO(
        TipoContacto medioNotificacion,
        String identificador
)
{}