package ar.edu.utn.frba.ddsi.donaciones.dto.necesidad;

import java.time.LocalDate;


public record NecesidadRequestUpdate(
        Long      beneficiarioId,
        String    descripcion,
        LocalDate fechaFinalizacion
) {}
