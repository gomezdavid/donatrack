package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.time.LocalDateTime;

public record InsigniaPublicaResponse(
        String nombre,
        String descripcion,
        String categoria,
        LocalDateTime fechaObtenida
) {}
