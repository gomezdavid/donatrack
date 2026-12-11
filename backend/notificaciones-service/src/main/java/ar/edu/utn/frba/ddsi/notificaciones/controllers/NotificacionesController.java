package ar.edu.utn.frba.ddsi.notificaciones.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@AllArgsConstructor
@RestController
@RequestMapping("/notificaciones")
public class NotificacionesController {

    private final NotificacionesService service;

    @PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public NotificacionResponse enviar(@RequestBody NotificacionRequest req) {
        return service.enviar(req);
    }

    @PreAuthorize("hasRole('ADMINISTRADOR') or (#destinatarioId != null and #destinatarioId == principal.id)")
    @GetMapping
    public Pagina<NotificacionResponse> findAll(
            @RequestParam(required = false) Long destinatarioId,
            @PageableDefault(sort = "fecha", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        return service.findAll(pageable, destinatarioId);
    }

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping("/{id}")
    public NotificacionResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }
}
