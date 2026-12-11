package ar.edu.utn.frba.ddsi.logistica.controllers;


import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.PlanificacionRutaResponse;
import ar.edu.utn.frba.ddsi.logistica.services.PlanificacionService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/planificacion")
@RequiredArgsConstructor
@PreAuthorize(ReglasAcceso.ADMIN_O_SERVICIO)
public class PlanificacionController {

    private final PlanificacionService planificacionService;

    @Value("${app.webhook.client-secret}")
    private String clientSecret;

    @PostMapping("/solicitar")
    public ResponseEntity<Void> solicitar() {
        planificacionService.solicitarPlanificacion();
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/{id}")
    public PlanificacionRutaResponse consultarEstado(@PathVariable Long id) {
        return planificacionService.findById(id);
    }
}
