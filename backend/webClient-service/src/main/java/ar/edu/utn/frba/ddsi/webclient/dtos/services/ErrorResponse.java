package ar.edu.utn.frba.ddsi.webclient.dtos.services;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp)
{}
