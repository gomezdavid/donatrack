package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.clients;

import java.time.LocalDateTime;

public record SubDonacionRequest(
        Long subdonacionId,
        LocalDateTime fecha,
        Double cantidad,
        String categoria,
        String subCategoria,
        String estado,
        Long beneficiarioAsignadoId
)
{}
