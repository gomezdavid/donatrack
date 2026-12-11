package ar.edu.utn.frba.ddsi.donaciones.dto.categoria;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;

import java.util.List;

public record CategoriaResponse(
        Long     id,
        String   descripcion,
        Atributo atributo,
        Pagina<SubCategoriaResponse> subcategorias
) {}
