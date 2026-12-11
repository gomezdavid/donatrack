package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

import java.time.LocalDate;

public record BienResponse(
		Long id,
        String descripcion,
        String mediaId,

        Double cantidad,
        Double pesoKG,
        Double volumenM3,

        String estadoUso,
        LocalDate vencimiento
) {}
