package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoUso;

import java.time.LocalDate;

public record BienNodo(
        Long id,
        Long subDonacionId,
        String descripcion,
        String mediaId,
        Double cantidad,
        Double pesoKG,
        Double volumenM3,
        EstadoUso estadoUso,
        LocalDate vencimiento
) {}
