package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

public record MisionProgresoResponse(
        Long id,
        String categoria,
        String nombre,
        String descripcion,
        Integer progresoActual,
        Integer progresoTotal,
        Integer progresoRestante,
        String estado
) {}
