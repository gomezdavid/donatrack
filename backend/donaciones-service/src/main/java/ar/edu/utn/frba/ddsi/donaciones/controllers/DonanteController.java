package ar.edu.utn.frba.ddsi.donaciones.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contactos;
import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.*;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;
import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/donantes")
public class DonanteController {
    private final DonanteService service;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/rubros")
    public List<Rubro> findAllRubros()
    {
        return service.findAllRubros();
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @GetMapping("/organizaciones")
    public List<TipoOrganizacion> findAllOrganizaciones()
    {
        return service.findAllOrganizaciones();
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping
    public Pagina<DonanteResponse> findAll(
            @RequestParam(name = "q", required = false) String q,
            Pageable pageable
    ) {
        return service.findAll(q, PageableValidator.validar(pageable));
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/{id}")
    public DonanteResponse findById(
            @PathVariable Long id
    ) {
        return service.findById(id);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping("/username/{username}")
    public DonanteResponse findByUsername(@PathVariable String username) {
        // TODO: cambiar para que se use donantes?username={username} y que webclient reciba una lista
        return service.findByUsername(username);
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DonanteResponse create(
            @RequestBody DonanteRequestCreate request
    ){
        validar(request);
        return service.create(request);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @PutMapping("/{id}")
    public DonanteResponse update(
            @PathVariable Long id,
            @RequestBody DonanteRequestUpdate request
    ) {
        if(request.direccion() != null)
            validar(request.direccion());
        return service.update(id, request);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(
            @PathVariable Long id
    ) {
        service.delete(id);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @PostMapping("/{id}/representantes")
    public DonanteResponse addRepresentante(
            @PathVariable Long id,
            @RequestBody RepresentanteRequest request
    ){
        validar(request);
        return service.agregarRepresentante(id, request);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SERVICIO') or #id1 == principal.id")
    @DeleteMapping("/{id1}/representantes/{id2}")
    public DonanteResponse deleteRepresentante(
            @PathVariable Long id1,
            @PathVariable Long id2
    ){
        return service.quitarRepresentante(id1, id2);
    }


    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/{id}/subdonaciones")
    public Pagina<SubDonacionResponse> findSubDonacionesByDonante(
            @PathVariable Long id,
            Pageable pageable
    ){
        return service.findSubDonacionesByDonante(id, PageableValidator.validar(pageable));
    }

    private void validar(DonanteRequestCreate req) {
        if(req.tipoDonante() == null)
            throw new BadRequestException("Se debe especificar el tipo de donanteId");

        if(req.tipoDonante() == TipoDonante.HUMANO) {
            if(req.nombre() == null || req.nombre().isBlank())
                throw new BadRequestException("el nombre es obligatorio");
            if(req.apellido() == null || req.apellido().isBlank())
                throw new BadRequestException("el apellido es obligatorio");
            if(req.fechaNacimiento() == null)
                throw new BadRequestException("la fecha de nacimiento es obligatoria");
            if(req.genero() == null || req.genero().isBlank())
                throw new BadRequestException("el género es obligatorio");
        } else {
            if(req.razonSocial() == null || req.razonSocial().isBlank())
                throw new BadRequestException("la razón social es obligatoria");
            if(req.tipoOrganizacion() == null)
                throw new BadRequestException("el tipo de organización es obligatorio");
            if(req.rubro() == null)
                throw new BadRequestException("el rubro es obligatorio");
        }

        if(req.documento() == null || req.documento().isBlank())
            throw new BadRequestException("el documento es obligatoria");
        if(req.mail() == null || req.mail().isBlank())
            throw new BadRequestException("el contacto predeterminado (mail) es obligatorio");
        if(!Contactos.mailValido(req.mail()))
            throw new BadRequestException("el mail no tiene un formato válido, ej: nombre@correo.com");

        validar(req.direccion());
        validar(req.usuario());
    }

    private void validar(RepresentanteRequest req){
        if(req.id() == null)
            throw new BadRequestException("el id del representanteId es obligatorio");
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

    private void validar(UsuarioRequest request) {
        if(request.username() == null || request.username().isBlank())
            throw new BadRequestException("el username es obligatorio");
        if(request.contrasena() == null || request.contrasena().isBlank())
            throw new BadRequestException("la contraseña es obligatorio");
    }
}
