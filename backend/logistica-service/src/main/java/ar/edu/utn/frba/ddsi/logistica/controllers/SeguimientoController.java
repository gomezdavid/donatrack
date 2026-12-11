package ar.edu.utn.frba.ddsi.logistica.controllers;

import ar.edu.utn.frba.ddsi.commons.PageableValidator;
import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.SeguimientoCamionResponse;
import ar.edu.utn.frba.ddsi.logistica.services.SeguimientoService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// monitoreo de camiones en tiempo real para el dashboard del administrador. va colgado de
// /camiones para no sumar otro prefijo al servicio (el literal le gana a /camiones/{usuarioId})
@RestController
@RequestMapping("/camiones/seguimiento")
@AllArgsConstructor
public class SeguimientoController {

    private final SeguimientoService seguimientoService;

    @PreAuthorize(ReglasAcceso.ADMIN)
    @GetMapping
    public Pagina<SeguimientoCamionResponse> seguimiento(Pageable pageable) {
        return seguimientoService.seguimientoCamiones(PageableValidator.validar(pageable));
    }
}
