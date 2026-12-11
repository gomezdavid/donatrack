package ar.edu.utn.frba.ddsi.donaciones.dto.importador;

import java.time.LocalDateTime;

public record ImportacionResponse(
        Long id,
        String path,
        LocalDateTime timestamp
) {}
