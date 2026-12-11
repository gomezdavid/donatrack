package ar.edu.utn.frba.ddsi.logistica.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.logistica.services.CamionService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/camiones")
@AllArgsConstructor
public class CamionController {

    private final CamionService camionService;

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CamionResponse create(@RequestBody CamionCreateRequest camion) {
        validar(camion);
        return camionService.create(camion);
    }

    @PreAuthorize(ReglasAcceso.CHOFER)
    @GetMapping
    public Pagina<CamionResponse> findAll(Pageable pageable) {
        return camionService.findAll(PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.CHOFER)
    @GetMapping("/{usuarioId}")
    public CamionResponse findById(@PathVariable Long usuarioId) {
        return camionService.findById(usuarioId);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @PutMapping("/{usuarioId}")
    public CamionResponse update(@PathVariable Long usuarioId, @RequestBody CamionUpdateRequest camion) {
        validarUpdate(camion);
        return camionService.update(usuarioId, camion);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @DeleteMapping("/{usuarioId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long usuarioId) {
        camionService.delete(usuarioId);
    }

    private void validar(CamionCreateRequest request) {
        if(request.usuarioId() == null)
            throw new BadRequestException("el id de usuario es obligatorio");
        if(request.patente() == null || request.patente().isBlank())
            throw new BadRequestException("la patente es obligatoria");
        if(request.capacidadDeVolumen() == null)
            throw new BadRequestException("la capacidad de volumen es obligatoria");
        if(request.capacidadDeCarga() == null)
            throw new BadRequestException("la capacidad de carga es obligatorio");
        if(request.altura() == null)
            throw new BadRequestException("la altura es obligatorio");
    }

    private void validarUpdate(CamionUpdateRequest request) {
        if(request.usuarioId() == null)
            throw new BadRequestException("el id de usuario es obligatorio");
        if(request.capacidadDeVolumen() == null)
            throw new BadRequestException("la capacidad de volumen es obligatoria");
        if(request.capacidadDeCarga() == null)
            throw new BadRequestException("la capacidad de carga es obligatorio");
        if(request.altura() == null)
            throw new BadRequestException("la altura es obligatorio");
    }
}
