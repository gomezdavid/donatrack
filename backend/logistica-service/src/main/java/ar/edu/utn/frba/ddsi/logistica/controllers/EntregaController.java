package ar.edu.utn.frba.ddsi.logistica.controllers;



import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.commons.auth.dto.UserAuthDTO;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada.DonacionAsignadaDTO;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.RecepcionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.filtro.EntregaFiltro;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.logistica.services.EntregaService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/entregas")
@AllArgsConstructor
public class EntregaController {

    private final EntregaService entregaService;

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping
    public EntregaResponse create(@RequestBody DonacionAsignadaDTO request) {
        // TODO: validar(request) en service
        return entregaService.create(request);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping
    public Pagina<EntregaResponse> findAll(
            @ModelAttribute EntregaFiltro filtro,
            Pageable pageable
    ) {
        return entregaService.findAll(filtro, PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/{id}")
    public EntregaResponse findById(@PathVariable Long id){
        return entregaService.findById(id);
    }

    @PreAuthorize(ReglasAcceso.CHOFER)
    @PostMapping("/{id}/estado")
    public EntregaResponse actualizar(
            @PathVariable Long id,
            @RequestBody ConfirmarEntregaRequest request
    ){
        validar(request);
        return entregaService.actualizarEntrega(id, request);
    }

    // la entidad confirma que recibio la entrega (ENTREGADA) o avisa que no le llego
    // (NO_RECIBIDA, con el motivo en razon)
    @PreAuthorize(ReglasAcceso.ADMIN_O_ENTIDAD)
    @PostMapping("/{id}/confirmar")
    public RecepcionResponse confirmarRecepcion(
            @PathVariable Long id,
            @RequestBody ConfirmarEntregaRequest request,
            Authentication auth
    ){
        validar(request);
        return entregaService.confirmarEntrega(id, request, entidadQueResponde(auth));
    }

    // si responde una entidad se controla que la entrega sea suya; admin y servicios no
    private Long entidadQueResponde(Authentication auth) {
        if (auth == null || !(auth.getPrincipal() instanceof UserAuthDTO usuario))
            return null;
        boolean esEntidad = auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_BENEFICIARIO".equals(a.getAuthority()));
        return esEntidad ? usuario.id() : null;
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping("/buscar")
    public Pagina<EntregaResponse> forzar(Pageable pageable){
        entregaService.getLastSubDonacionesAsignadas();
        return entregaService.findAll(null, pageable);
    }

    void validar(ConfirmarEntregaRequest req){
        if(req.estado() == null)
            throw new BadRequestException("se debe especificar el estado");
        if(req.imagen() != null && req.imagen().isBlank())
            throw new BadRequestException("si se envia una imagen debe estar completa");
        if(req.razon() == null || req.razon().isBlank())
            throw new BadRequestException("se debe especificar la razón");
    }
}
