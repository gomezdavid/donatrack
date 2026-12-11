package ar.edu.utn.frba.ddsi.notificaciones.dto.err;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp)
{}
