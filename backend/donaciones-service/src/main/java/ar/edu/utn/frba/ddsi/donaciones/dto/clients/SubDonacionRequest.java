package ar.edu.utn.frba.ddsi.donaciones.dto.clients;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

import java.time.LocalDateTime;

public record SubDonacionRequest(
        Long subdonacionId,
        LocalDateTime fecha,
        Double cantidad,
        String categoria,
        String subCategoria,
        EstadoDonacion estado,
        Long beneficiarioAsignadoId
)
{}
