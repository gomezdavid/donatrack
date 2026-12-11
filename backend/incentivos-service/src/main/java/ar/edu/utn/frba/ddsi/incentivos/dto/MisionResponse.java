package ar.edu.utn.frba.ddsi.incentivos.dto;

public record MisionResponse(
        String nombre,
        String descripcion,
        Integer progresoActual,
        Integer progresoTotal,
        boolean completada
) {}
