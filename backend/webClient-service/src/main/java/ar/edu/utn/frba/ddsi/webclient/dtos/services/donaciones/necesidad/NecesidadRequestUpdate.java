package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad;

import java.time.LocalDate;


public record NecesidadRequestUpdate(
        Long      beneficiarioId,
        String    descripcion,
        LocalDate fechaFinalizacion
) {}
