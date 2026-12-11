package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.*;


import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.CategoriaFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubCategoriaFiltro;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.donaciones.services.CategoriaService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@AllArgsConstructor
@RestController
public class CategoriaController {
    private final CategoriaService service;

    /****************************
     *        ENDPOINTS         *
     ****************************/

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/categorias")
    public Pagina<CategoriaResponse> findAllCategorias(
            @ModelAttribute CategoriaFiltro filtro,
            Pageable pageable
    ) {
        return service.findAllCategorias(filtro, PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PostMapping("/categorias")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoriaResponse createCategoria(
            @RequestBody CategoriaRequestCreate request
    ) {
        validar(request);
        return service.createCategoria(request);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/categorias/{id}")
    public CategoriaResponse findCategoriaById(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return service.findCategoriaById(id, PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PutMapping("/categorias/{id}")
    public CategoriaResponse updateCategoria(
            @PathVariable Long id,
            @RequestBody  CategoriaRequestUpdate request
    ) {
        validar(request);
        return service.updateCategoria(id, request);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PostMapping("/categorias/{id}/subcategorias")
    @ResponseStatus(HttpStatus.CREATED)
    public SubCategoriaResponse createSubCategoria(
            @PathVariable Long id,
            @RequestBody SubCategoriaRequestCreate request
    ) {
        validar(request);
        return service.createSubCategoria(id, request);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/subcategorias")
    public Pagina<SubCategoriaResponse> findAllSubCategorias(
            @ModelAttribute SubCategoriaFiltro filtro,
            Pageable pageable
    ) {
        return service.findAllSubCategorias(filtro, PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/subcategorias/{id}")
    public SubCategoriaResponse findSubCategoriaById(
            @PathVariable Long id
    ) {
        return service.findSubCategoriaById(id);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PutMapping("/subcategorias/{id}")
    public SubCategoriaResponse updateSubCategoria(
            @PathVariable Long id,
            @RequestBody SubCategoriaRequestUpdate request
    ) {
        validar(request);
        return service.updateSubCategoria(id, request);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @DeleteMapping("/categorias/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategoria(
            @PathVariable Long id
    ) {
        service.deleteCategoria(id);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @DeleteMapping("/subcategorias/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubCategoria(
            @PathVariable Long id
    ) {
        service.deleteSubCategoria(id);
    }

    /****************************
     *          UTILS           *
     ****************************/

    private void validar(CategoriaRequestCreate request) {
        if(request.descripcion() == null || request.descripcion().isBlank())
            throw new BadRequestException("la descripción es obligatoria");
        if(request.atributo() == null)
            throw new BadRequestException("asignar un atributo es obligatorio");
    }

    private void validar(CategoriaRequestUpdate request) {
        if(request.descripcion() == null || request.descripcion().isBlank())
            throw new BadRequestException("la descripción es obligatoria");
    }

    private void validar(SubCategoriaRequestCreate request) {
        if(request.descripcion() == null || request.descripcion().isBlank())
            throw new BadRequestException("la descripción es obligatoria");
        if(request.unidad() == null)
            throw new BadRequestException("la subcategoría debe contener una unidad");
    }

    private void validar(SubCategoriaRequestUpdate request) {
        if(request.descripcion() == null || request.descripcion().isBlank())
            throw new BadRequestException("la descripción es obligatoria");
    }
}
