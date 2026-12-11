package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.CategoriaResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import org.springframework.data.domain.Page;

public class CategoriaMapper {
    public static CategoriaResponse toResponse(Categoria categoria, Page<SubCategoria> subcategorias){
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getDescripcion(),
                categoria.getAtributo(),
                PaginaMapper.toResponse(subcategorias, CategoriaMapper::toResponse)
        );
    }

    public static CategoriaResponse toResponse(Categoria categoria){
        return new CategoriaResponse(
                categoria.getId(),
                categoria.getDescripcion(),
                categoria.getAtributo(),
                null
        );
    }

    public static SubCategoriaResponse toResponse(SubCategoria subCategoria){
        return new SubCategoriaResponse(
                subCategoria.getId(),
                subCategoria.getCategoria().getId(),
                subCategoria.getDescripcion(),
                subCategoria.getUnidadMinima()
        );
    }
}
