package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.CategoriaFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubCategoriaFiltro;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.CategoriaMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.PaginaMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.SubCategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.CategoriaSpecifications;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.SubCategoriaSpecifications;
import ar.edu.utn.frba.ddsi.donaciones.services.CategoriaService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;

@AllArgsConstructor
@Service
public class CategoriaServiceImpl implements CategoriaService {
    private final CategoriasRepository    categoriasRepository;
    private final SubCategoriasRepository subCategoriaRepository;

    @Override
    public Pagina<CategoriaResponse> findAllCategorias(CategoriaFiltro filtro, Pageable pageable) {
        Page<Categoria> page = categoriasRepository.findAll(
                CategoriaSpecifications.from(filtro),
                pageable
        );
        return PaginaMapper.toResponse(page, CategoriaMapper::toResponse);
    }

    @Override
    public Pagina<SubCategoriaResponse> findAllSubCategorias(SubCategoriaFiltro filtro, Pageable pageable) {
        Page<SubCategoria> page = subCategoriaRepository.findAll(
                SubCategoriaSpecifications.from(filtro),
                pageable
        );
        return PaginaMapper.toResponse(page, CategoriaMapper::toResponse);
    }

    @Override
    public CategoriaResponse findCategoriaById(Long id, Pageable pageable) {
        Categoria categoria = getCategoria(id);
        Page<SubCategoria> subcategorias = subCategoriaRepository
                .findByCategoriaIdAndActivoTrue(categoria.getId(), pageable);
        return CategoriaMapper.toResponse(categoria, subcategorias);
    }

    @Override
    public SubCategoriaResponse findSubCategoriaById(Long id) {
        return CategoriaMapper.toResponse(getSubCategoria(id));
    }

    @Override
    public CategoriaResponse createCategoria(CategoriaRequestCreate request) {
        Categoria cat = Categoria
                .builder()
                .descripcion(request.descripcion())
                .atributo(request.atributo())
                .subCategorias(new ArrayList<>())
                .build();

        categoriasRepository.save(cat);
        return CategoriaMapper.toResponse(cat);
    }

    @Override
    public SubCategoriaResponse createSubCategoria(Long id, SubCategoriaRequestCreate request) {
        Categoria cat = getCategoria(id);

        SubCategoria sub = SubCategoria.builder()
                .categoria(cat)
                .descripcion(request.descripcion())
                .unidadMinima(request.unidad())
                .build();

        if (cat.getSubCategorias() != null) {
            cat.getSubCategorias().add(sub);
        }
        subCategoriaRepository.save(sub);

        return CategoriaMapper.toResponse(sub);
    }

    @Override
    public CategoriaResponse updateCategoria(Long id, CategoriaRequestUpdate request) {
        Categoria cat = getCategoria(id);

        cat.setFechaModificacion(LocalDateTime.now());
        cat.setDescripcion(request.descripcion());

        categoriasRepository.save(cat);
        return CategoriaMapper.toResponse(cat);
    }

    @Override
    public SubCategoriaResponse updateSubCategoria(Long id, SubCategoriaRequestUpdate request) {
        SubCategoria sub = getSubCategoria(id);

        sub.setFechaModificacion(LocalDateTime.now());
        sub.setDescripcion(request.descripcion());

        subCategoriaRepository.save(sub);
        return CategoriaMapper.toResponse(sub);
    }

    @Override
    public void deleteCategoria(Long id) {
        Categoria cat = getCategoria(id);

        cat.setFechaBaja(LocalDateTime.now());
        cat.setActivo(false);

        categoriasRepository.save(cat);
    }

    @Override
    public void deleteSubCategoria(Long id) {
        SubCategoria sub = getSubCategoria(id);

        sub.setFechaBaja(LocalDateTime.now());
        sub.setActivo(false);

        subCategoriaRepository.save(sub);
    }

    /****************************
     *          UTILS           *
     ****************************/
    
    private Categoria getCategoria(Long id) {
        return categoriasRepository
                .findByIdAndActivoTrue(id)
                .orElseThrow(()->new ResourceNotFoundException("La categoría no existe"));
    }

    private SubCategoria getSubCategoria(Long id) {
        return subCategoriaRepository
                .findByIdAndActivoTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("la subCategoria no existe"));
    }
}
