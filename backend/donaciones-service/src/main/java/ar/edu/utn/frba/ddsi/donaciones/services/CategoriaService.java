package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.CategoriaFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubCategoriaFiltro;
import org.springframework.data.domain.Pageable;


public interface CategoriaService {

    Pagina<CategoriaResponse>    findAllCategorias(CategoriaFiltro filtro, Pageable pageable);
    Pagina<SubCategoriaResponse> findAllSubCategorias(SubCategoriaFiltro filtro, Pageable pageable);

    CategoriaResponse    findCategoriaById   (Long id, Pageable pageable);
    SubCategoriaResponse findSubCategoriaById(Long id);

    CategoriaResponse    createCategoria   (CategoriaRequestCreate request);
    SubCategoriaResponse createSubCategoria(Long id, SubCategoriaRequestCreate request);

    CategoriaResponse    updateCategoria   (Long id, CategoriaRequestUpdate request);
    SubCategoriaResponse updateSubCategoria(Long id, SubCategoriaRequestUpdate request);

    void deleteCategoria(Long id);
    void deleteSubCategoria(Long id);
}

