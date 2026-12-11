package ar.edu.utn.frba.ddsi.autenticacion.controllers;

import ar.edu.utn.frba.ddsi.autenticacion.dto.filtro.UsuarioFiltro;
import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.autenticacion.dto.Pagina;
import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.*;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.autenticacion.services.UsuarioService;
import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.UsuarioResponse;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/usuarios")
@PreAuthorize(ReglasAcceso.ADMIN)
public class UsuarioController {
    private final UsuarioService service;

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @GetMapping
    public Pagina<UsuarioResponse> findAll(
            UsuarioFiltro filtro,
            Pageable pageable
    ) {
        return service.findAll(filtro, PageableValidator.validar(pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    public UsuarioResponse create(@RequestBody UsuarioRequest request){
        validar(request);
        return service.create(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    public UsuarioResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    public UsuarioResponse update(
            @PathVariable Long id,
            @RequestBody UsuarioRequest request
    ) {
        validar(request);
        return service.update(id, request);
    }


    @PreAuthorize(ReglasAcceso.PROPIO)
    @PutMapping("/{id}/contrasena")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cambiarContrasena(
            @PathVariable Long id,
            @RequestBody ContrasenaRequest request
    ) {
        System.out.println("llegue");
        if(request.actual() == null || request.actual().isBlank())
            throw new BadRequestException("ingresá tu contraseña actual");
        if(request.nueva() == null || request.nueva().length() < 6)
            throw new BadRequestException("la contraseña nueva tiene que tener al menos 6 caracteres");
        System.out.println("llegue");
        service.cambiarContrasena(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PutMapping("/{id}/permisos")
    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateRoles(
            @PathVariable Long id,
            @RequestBody PermisoRequest request
    ) {
        validar(request.permisos());
        service.updatePermisos(id, request);
    }

    void validar(UsuarioRequest request) {
        if(request.username() == null || request.username().isBlank())
            throw new BadRequestException("el username es obligatorio");
        if(request.contrasena() == null || request.contrasena().isBlank())
            throw new BadRequestException("la contraseña es obligatoria");
        if(request.rol() == null)
            throw new BadRequestException("el rol es obligatorio");

        validar(request.permisos());
    }

    void validar(List<Permiso> permisos){
        if(permisos == null)
            throw new BadRequestException("se debe especificar una lista de permisos (puede ser vacía)");
    }
}
