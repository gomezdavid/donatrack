package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

public record EstadoSubDonacionRequest(
        Long           usuarioId,
        EstadoDonacion estado,
        String         razon
) {}
