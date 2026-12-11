package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.time.LocalDateTime;

// vista del propio donante: trae todas sus insignias, visibles o no
public record InsigniasResponse(
        Long id,
        String nombre,
        String descripcion,
        String categoria,
        LocalDateTime fechaObtenida,
        boolean visible
) {
}
