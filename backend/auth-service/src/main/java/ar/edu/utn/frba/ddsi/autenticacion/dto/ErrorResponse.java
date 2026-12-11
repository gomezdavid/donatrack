package ar.edu.utn.frba.ddsi.autenticacion.dto;

import java.time.Instant;

public record ErrorResponse(
        String error,
        String message,
        Instant timestamp)
{}
