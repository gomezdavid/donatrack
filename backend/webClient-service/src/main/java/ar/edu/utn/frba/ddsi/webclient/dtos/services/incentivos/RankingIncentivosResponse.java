package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

import java.util.List;

public record RankingIncentivosResponse(
        String periodo,
        List<EntradaRankingResponse> top
) {}
