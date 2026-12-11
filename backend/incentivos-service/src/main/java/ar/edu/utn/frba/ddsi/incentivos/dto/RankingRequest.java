package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.util.List;

// el ranking del mes ya calculado por el workflow de n8n, en orden (el primero es el puesto 1)
public record RankingRequest(
        List<RankingEntryResponse> top
) {}
