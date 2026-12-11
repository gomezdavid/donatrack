package ar.edu.utn.frba.ddsi.incentivos.dto;

public record RankingEntryResponse(
        Long donanteId,
        String nombre,
        Integer misionesCumplidas
) {}
