package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

import java.time.LocalDateTime;

public record InsigniaPublicaResponse(
        String nombre,
        String descripcion,
        String categoria,
        LocalDateTime fechaObtenida
) {}
