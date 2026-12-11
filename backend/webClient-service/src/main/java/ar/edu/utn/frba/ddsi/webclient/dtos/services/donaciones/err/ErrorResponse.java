package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.err;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp)
{}
