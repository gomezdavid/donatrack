package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

import java.util.List;

public record PerfilPublicoResponse(
        Long donanteId,
        String nombre,
        String categoria,
        List<InsigniaPublicaResponse> insignias
) {}
