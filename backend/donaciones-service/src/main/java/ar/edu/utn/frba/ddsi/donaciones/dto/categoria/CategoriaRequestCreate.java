package ar.edu.utn.frba.ddsi.donaciones.dto.categoria;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;

public record CategoriaRequestCreate(
        String descripcion,
        Atributo atributo
) {
}
