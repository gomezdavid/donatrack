package ar.edu.utn.frba.ddsi.donaciones.dto.err;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp)
{}
