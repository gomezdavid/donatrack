package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

public record EstadoSubDonacionResponse(
		Long           id,
        Long           usuarioId,
        EstadoDonacion estado,
        String         razon,
        String         mediaId
) {}
