package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

import java.time.LocalDateTime;

public record EstadoSubDonacionNodo(
        Long id,
        Long subDonacionId,
        Long usuarioId,
        EstadoDonacion estado,
        EstadoDonacion estadoAnterior,
        String razon,
        String mediaId,
        LocalDateTime fecha
) {}
