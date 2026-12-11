package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.NecesidadFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.*;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/necesidades")
public class NecesidadController {
    private final NecesidadService service;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/estados")
    public List<EstadoNecesidad> findAllEstadosNecesidad() {
        return service.findAllEstados();
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping("/reiniciarVencidas")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reiniciarNecesidadesVencidas() {
        service.reiniciarVencidas();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping
    public Pagina<NecesidadResponse> findAllNecesidades(
            @ModelAttribute NecesidadFiltro filtro,
            Pageable pageable
    ) {
        return service.findAll(filtro, pageable);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    public NecesidadResponse findNecesidadById(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return service.findNecesidadById(id, pageable);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("pedidos/{id}")
    public PedidoResponse findPedidoById(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return service.findPedidoById(id, pageable);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SERVICIO') or (hasRole('BENEFICIARIO') and #request.beneficiarioId() == principal.id)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NecesidadResponse createNecesidad(
            @RequestBody NecesidadRequestCreate request,
            Pageable pageable
    ) {
        validar(request);
        return service.create(request, pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_ENTIDAD)
    @PutMapping("/{id}")
    public NecesidadResponse updateNecesidad(
            @PathVariable Long id,
            @RequestBody NecesidadRequestUpdate request,
            Pageable pageable
    ) {
        validar(request);
        return service.update(id, request, pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_ENTIDAD)
    @PutMapping("/pedidos/{id}")
    public PedidoResponse updatePedido(
            @PathVariable Long id,
            @RequestBody PedidoRequestUpdate request,
            Pageable pageable
    ){
        validar(request);
        return service.updatePedido(id, request, pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PostMapping("/{id}/subdonaciones")
    public PedidoResponse asignarSubDonacion(
            @PathVariable Long id,
            @RequestBody AsignacionPedidoRequest request,
            Pageable pageable
    ) {
        validar(request);
        return service.asignarSubDonacion(id, request, pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PostMapping("pedidos/{id1}/subdonaciones/{id2}")
    public PedidoResponse eliminarSubDonacion(
            @PathVariable Long id1,
            @PathVariable Long id2,
            Pageable pageable
    ) {
        return service.eliminarSubDonacion(id1, id2, pageable);
    }

    private void validar(AsignacionPedidoRequest request) {
        if(request.subDonacionId() == null)
            throw new BadRequestException("el id de la subdonación es obligatorio");
        if(request.usuarioId() == null)
            throw new BadRequestException("el id del usuario responsable es obligatorio");
    }

    private void validar(NecesidadRequestCreate request){
        if(request.beneficiarioId() == null)
            throw new BadRequestException("el id del beneficiarioId es obligatorio");
        if(request.descripcion() == null || request.descripcion().isBlank())
            throw new BadRequestException("la descripción de la necesidad es obligatoria");
        if(request.pedidos() == null || request.pedidos().isEmpty())
            throw new BadRequestException("al menos un pedido es obligatorio");

        request.pedidos().forEach(this::validar);
    }

    private void validar(NecesidadRequestUpdate request){
        if(request.beneficiarioId() == null)
            throw new BadRequestException("el id del beneficiarioId es obligatorio");
        if(request.descripcion() == null || request.descripcion().isBlank())
            throw new BadRequestException("la descripción de la necesidad es obligatoria");
    }

    private void validar(PedidoRequestCreate request){
        if(request.subCategoriaId() == null)
            throw new BadRequestException("la subcategoría es obligatoria");
        if(request.objetivo() == null)
            throw new BadRequestException("la cantidad objetivo es obligatoria");
        if(request.objetivo() <= 0)
            throw new BadRequestException("la cantidad objetivo debe ser mayor a cero");
    }

    private void validar(PedidoRequestUpdate request){
        if(request.objetivo() == null)
            throw new BadRequestException("la cantidad objetivo es obligatoria");
        if(request.objetivo() <= 0)
            throw new BadRequestException("la cantidad objetivo debe ser mayor a cero");
    }
}
