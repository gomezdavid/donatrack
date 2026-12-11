package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador;

import java.time.LocalDateTime;

public record ImportacionResponse(
        Long id,
        String path,
        LocalDateTime timestamp
) {}
