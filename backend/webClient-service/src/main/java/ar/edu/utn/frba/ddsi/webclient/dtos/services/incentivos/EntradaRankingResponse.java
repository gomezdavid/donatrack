package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

public record EntradaRankingResponse(
        Long donanteId,
        String nombre,
        Integer misionesCumplidas
) {}
