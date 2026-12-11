package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoUso;

import java.time.LocalDate;

public record BienRequestCreate(
        Long subCategoriaId,
        String mediaId,
        String descripcion,

        Double cantidad,
        Double pesoKG,
        Double volumenM3,

        EstadoUso estadoUso,
        LocalDate vencimiento
) {}
