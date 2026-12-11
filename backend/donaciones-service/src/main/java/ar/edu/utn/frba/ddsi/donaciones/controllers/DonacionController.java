package ar.edu.utn.frba.ddsi.donaciones.controllers;



import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.DonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubDonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.services.DonacionService;
import lombok.AllArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Set;

@AllArgsConstructor
@RestController
@RequestMapping("/donaciones")
public class DonacionController {
    private final DonacionService service;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/estados")
    public List<EstadoDonacion> findAllEstadosDonacion() {
        return service.findAllEstadosDonacion();
    }

    // para que los clientes sepan que cambios de estado acepta cada estado
    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/estados/transiciones")
    public Map<EstadoDonacion, Set<EstadoDonacion>> findAllTransiciones() {
        return service.findAllTransiciones();
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping
    public Pagina<DonacionResponse> findAllDonaciones(
            @ModelAttribute DonacionFiltro filtro,
            Pageable pageable
    ) {
        return service.findAllDonaciones(filtro, pageable);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SERVICIO') or (hasRole('DONANTE') and #filtro.donanteId() == principal.id) or (hasRole('BENEFICIARIO') and #filtro.beneficiarioId() == principal.id)")
    @GetMapping("/subdonaciones")
    public Pagina<SubDonacionResponse> findAllSubDonaciones(
            @ModelAttribute SubDonacionFiltro filtro,
            Pageable pageable
    ) {
        return service.findAllSubDonaciones(filtro, pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping("/{id}")
    public DonacionResponse getDonacionById(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return service.findDonacionById(id, pageable);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/subdonaciones/{id}")
    public SubDonacionResponse getSubDonacionById(
            @PathVariable Long id,
            @Qualifier("bienes") Pageable bienesPageable,
            @Qualifier("estados") Pageable estadosPageable
    ) {
        return service.findSubDonacionById(id, bienesPageable, estadosPageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonacionResponse createDonacion(
            @RequestBody DonacionRequestCreate request,
            Pageable pageable
    ) {
        validar(request);
        return service.createDonacion(request, pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PutMapping("/{id}")
    public DonacionResponse updateDonacionById(
            @PathVariable Long id,
            @RequestBody DonacionRequestUpdate request,
            Pageable pageable
    ) {
        validar(request);
        return service.updateDonacion(id, request, pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PutMapping("/bienes/{id}")
    public BienResponse updateBienById(
            @PathVariable Long id,
            BienRequestUpdate request
    ) {
        validar(request);
        return service.updateBien(id, request);
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping("/subdonaciones/{id}/estado")
    public EstadoSubDonacionResponse updateEstado(
            @PathVariable Long id,
            @RequestBody EstadoSubDonacionRequest request
    ) {
        validar(request);
        return service.updateEstadoSubDonacion(id, request);
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @GetMapping("/entregables")
    public Pagina<EntregaResponse> findAllEntregables(
            Pageable pageable
    ) {
        return service.findAllEntregables(pageable);
    }

    /****************************
     *          UTILS           *
     ****************************/

    private void validar(BienRequestCreate request) {
        if(request.subCategoriaId() == null)
            throw new BadRequestException("el id de subCategoria es obligatorio");
        if(request.descripcion() == null || request.descripcion().isEmpty())
            throw new BadRequestException("la descripción es obligatoria");
        if(request.cantidad() == null)
            throw new BadRequestException("la cantidad es obligatoria");
        if(request.pesoKG() == null)
            throw new BadRequestException("el peso en KG es obligatorio");
        if(request.volumenM3() == null)
            throw new BadRequestException("el volumen en m3 es obligatorio");
    }

    private void validar(BienRequestUpdate request) {
        if(request.descripcion() == null || request.descripcion().isEmpty())
            throw new BadRequestException("la descripción es obligatoria");
        if(request.cantidad() == null)
            throw new BadRequestException("la cantidad es obligatoria");
        if(request.pesoKG() == null)
            throw new BadRequestException("el peso en KG es obligatorio");
        if(request.volumenM3() == null)
            throw new BadRequestException("el volumen en m3 es obligatorio");
    }

    private void validar(DonacionRequestCreate request) {
        if(request.donanteId() == null)
            throw new BadRequestException("el id de donante es obligatorio");
        if(request.descripcion() == null || request.descripcion().isEmpty())
            throw new BadRequestException("la descripción es obligatoria");

        validar(request.bienes());
    }

    private void validar(DonacionRequestUpdate request) {
        if(request.donanteId() == null)
            throw new BadRequestException("el id de donante es obligatorio");
        if(request.descripcion() == null || request.descripcion().isEmpty())
            throw new BadRequestException("la descripción es obligatoria");
    }

    private void validar(List<BienRequestCreate> requests){
        if(requests == null || requests.isEmpty())
            throw new BadRequestException("la lista de bienes es obligatoria");
        requests.forEach(this::validar);
    }

    private void validar(EstadoSubDonacionRequest request) {
        if(request.usuarioId() == null)
            throw new BadRequestException("el id de usuario es obligatorio");
        if(request.estado() == null)
            throw new BadRequestException("el estado es obligatorio");
        if(request.razon() == null || request.razon().isEmpty())
            throw new BadRequestException("la razon es obligatoria");
    }
}