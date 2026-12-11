package ar.edu.utn.frba.ddsi.incentivos.dto;

public record ResumenDonanteDTO(
        Long donanteId,
        String nombreCompleto,
        int misionesCompletadas
) {}
