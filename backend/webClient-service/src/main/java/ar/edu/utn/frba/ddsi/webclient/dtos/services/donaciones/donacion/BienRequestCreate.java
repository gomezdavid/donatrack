package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

import java.time.LocalDate;

public record BienRequestCreate(
        Long subCategoriaId,
        String mediaId,
        String descripcion,

        Double cantidad,
        Double pesoKG,
        Double volumenM3,

        String estadoUso,
        LocalDate vencimiento
) {}
