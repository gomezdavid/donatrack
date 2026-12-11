package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;

public record SubCategoriaNodo(
        Long id,
        String descripcion,
        Unidad unidad,
        Long categoriaId,
        String categoriaDescripcion
) {
    // la categoria viene en el mismo select (join), no hace falta otro lote
    public CategoriaNodo categoria() {
        return categoriaId == null ? null : new CategoriaNodo(categoriaId, categoriaDescripcion);
    }

    public record CategoriaNodo(Long id, String descripcion) {}
}
