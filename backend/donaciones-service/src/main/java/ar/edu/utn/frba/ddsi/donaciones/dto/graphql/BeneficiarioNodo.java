package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;

public record BeneficiarioNodo(
        Long id,
        String razonSocial,
        TipoEntidad tipoEntidad,
        String direccion
) {}
