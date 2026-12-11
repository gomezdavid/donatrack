package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

public record MisionResponse(
        String nombre,
        String descripcion,
        Integer progresoActual,
        Integer progresoTotal,
        boolean completada
) {}
