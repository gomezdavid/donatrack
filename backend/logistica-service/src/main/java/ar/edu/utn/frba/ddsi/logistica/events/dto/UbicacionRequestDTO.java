package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.time.LocalDateTime;

public record UbicacionRequestDTO(
        String camionId,
        Double latitud,
        Double longitud,
        Double velocidad,
        LocalDateTime timestamp
) {}
