package ar.edu.utn.frba.ddsi.notificaciones.controllers;


import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.notificaciones.dto.ContactoRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.services.DestinatarioService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@AllArgsConstructor
@RestController
@RequestMapping("/destinatarios")
public class DestinatarioController {

    private final DestinatarioService destinatarioService;

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping
    public Pagina<DestinatarioResponse> findAll(
            Pageable pageable
    ) {
        return destinatarioService.findAll(pageable);
    }

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @GetMapping(params = "mail")
    public List<DestinatarioResponse> findByMail(
            @RequestParam String mail
    ) {
        if (mail.isBlank())
            throw new BadRequestException("El mail es obligatorio");
        return destinatarioService.findByMail(mail);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/{id}")
    public DestinatarioResponse findById(
            @PathVariable Long id
    ) {
        return destinatarioService.findById(id);
    }

    @PreAuthorize("hasAnyRole('ADMINISTRADOR','SERVICIO') or #destinatario.usuarioId() == principal.id")
    @PostMapping
    public DestinatarioResponse create(
            @RequestBody DestinatarioRequest destinatario
    ) {
        validar(destinatario);
        return  destinatarioService.create(destinatario);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @PostMapping("/{id}/contactos")
    public DestinatarioResponse agregarContacto(
            @PathVariable Long id,
            @RequestBody ContactoRequest contacto
    ) {
        validar(contacto);
        return destinatarioService.agregarContacto(id, contacto);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @PutMapping("/{id}/contactos/{medio}")
    public DestinatarioResponse setContactoPredeterminado(
            @PathVariable Long id,
            @PathVariable MedioNotificacion medio
    ) {
        return destinatarioService.setContactoPredeterminado(id, medio);

    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @PutMapping("/{id}/contactos")
    public DestinatarioResponse updateContacto(
            @PathVariable Long id,
            @RequestBody  ContactoRequest contactoRequest
    ) {
        validar(contactoRequest);
        return destinatarioService.updateContacto(id, contactoRequest);
    }

    @PreAuthorize(ReglasAcceso.PROPIO)
    @DeleteMapping("/{id}/contactos/{medio}")
    public DestinatarioResponse deleteContacto(
            @PathVariable Long id,
            @PathVariable MedioNotificacion medio
    ) {
        return destinatarioService.deleteContacto(id, medio);

    }

    private void validar(ContactoRequest contactoRequest) {
        if (contactoRequest.medioNotificacion() == null)
            throw new BadRequestException("El medio de notificacion es obligatorio");

        if (contactoRequest.identificador() == null || contactoRequest.identificador().isBlank())
            throw new BadRequestException("El identificador es obligatorio");

    }

    private void validar(DestinatarioRequest destinatarioRequest) {
        if (destinatarioRequest.usuarioId() == null)
            throw new BadRequestException("El id de usuario es obligatorio");

        validar(destinatarioRequest.contactoPredeterminado());
        if (destinatarioRequest.contactos() == null || destinatarioRequest.contactos().isEmpty())
            throw new BadRequestException("La lista de contactos no puede estar vacia");

        destinatarioRequest.contactos().forEach(this::validar);

    }
}
