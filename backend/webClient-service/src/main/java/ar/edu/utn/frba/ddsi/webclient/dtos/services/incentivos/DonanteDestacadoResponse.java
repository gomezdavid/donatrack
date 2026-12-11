package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

import java.util.List;

public record DonanteDestacadoResponse(
        Integer puesto,
        Long donanteId,
        String nombre,
        String categoria,
        Integer misionesCumplidas,
        List<InsigniaPublicaResponse> insignias
) {}
