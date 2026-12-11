package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.BeneficiarioFiltro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contactos;

import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioRequestUpdate;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.services.BeneficiarioService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/beneficiarios")
public class BeneficiarioController {
    private final BeneficiarioService service;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/tipos")
    public List<TipoEntidad> findAllTiposEntidad()
    {
        return service.findAllTiposEntidad();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping
    public Pagina<BeneficiarioResponse> findAll(
            @ModelAttribute BeneficiarioFiltro filtro,
            Pageable pageable
    ) {
        return service.findAll(filtro, PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/{id}")
    public BeneficiarioResponse findById(
            @PathVariable Long id
    ) {
        return service.findById(id);
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BeneficiarioResponse create(
            @RequestBody BeneficiarioRequestCreate request
    ) {
        validar(request);
        return service.create(request);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @PutMapping("/{id}")
    public BeneficiarioResponse update(
            @PathVariable Long id,
            @RequestBody BeneficiarioRequestUpdate request
    ) {
        validar(request);
        return service.update(id, request);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/{id}/necesidades")
    public Pagina<NecesidadResponse> findNecesidadesByBeneficiario(
            @PathVariable Long id,
            Pageable pageable
    ) {
        return service.findNecesidadesByBeneficiarioId(id, pageable);
    }

    /****************************
     *          UTILS           *
     ****************************/

    private void validar(BeneficiarioRequestCreate request) {
        if(request.razon() == null || request.razon().isBlank())
            throw new BadRequestException("la razón social es obligatoria");
        if(request.tipoEntidad() == null)
            throw new BadRequestException("el tipo de entidad es obligatorio");
        if(request.telefono() == null || request.telefono().isEmpty())
            throw new BadRequestException("el teléfono es obligatorio");
        // mismo formato que pide notificaciones, sino el destinatario no se crea
        if(!Contactos.telefonoValido(request.telefono()))
            throw new BadRequestException("el teléfono tiene que tener código de país y de área, ej: +54 9 11 4000-1111");
        if(request.mail() == null || request.mail().isBlank())
            throw new BadRequestException("el mail del representante es obligatorio");
        if(!Contactos.mailValido(request.mail()))
            throw new BadRequestException("el mail no tiene un formato válido, ej: nombre@correo.com");

        validar(request.direccion());
        validar(request.usuario());
    }

    private void validar(DireccionRequest dir) {
        if(dir == null)
            throw new BadRequestException("los datos de la direccion son obligatorios");
        if(dir.provincia() == null || dir.provincia().isBlank())
            throw new BadRequestException("la provincia es obligatoria");
        if(dir.calle() == null || dir.calle().isBlank())
            throw new BadRequestException("la calle es obligatoria");
        if(dir.altura() == null || dir.altura() < 0)
            throw new BadRequestException("La altura es obligatoria");
    }

    private void validar(BeneficiarioRequestUpdate request) {
        if(request.razon() == null || request.razon().isBlank())
            throw new BadRequestException("la razón social es obligatoria");
        if(request.tipoEntidad() == null)
            throw new BadRequestException("el tipo de entidad es obligatorio");

        if(request.direccion() != null)
            validar(request.direccion());
    }

    private void validar(UsuarioRequest request) {
        if(request.username() == null || request.username().isBlank())
            throw new BadRequestException("el username es obligatorio");
        if(request.contrasena() == null || request.contrasena().isBlank())
            throw new BadRequestException("la contraseña es obligatorio");
    }
}
