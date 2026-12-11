package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record DonacionNodo(
        Long id,
        LocalDate fecha,
        String descripcion,
        Long donanteId,
        Long representanteId,
        LocalDateTime fechaAlta
) {}
