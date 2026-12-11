package ar.edu.utn.frba.ddsi.donaciones.dto.categoria;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;

public record SubCategoriaResponse(
        Long   id,
		Long   categoriaId,
        String descripcion,
        Unidad unidad
) {}
