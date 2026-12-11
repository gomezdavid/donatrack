package ar.edu.utn.frba.ddsi.incentivos.dto;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.Ranking;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.RankingEntry;

import java.time.YearMonth;
import java.util.List;

public record RankingResponse(
        YearMonth periodo,
        List<RankingEntryResponse> top
) {}
