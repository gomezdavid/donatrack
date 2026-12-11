package ar.edu.utn.frba.ddsi.incentivos.dto;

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
