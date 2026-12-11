package ar.edu.utn.frba.ddsi.incentivos.controllers;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import org.springframework.security.access.prepost.PreAuthorize;
import ar.edu.utn.frba.ddsi.incentivos.dto.MetricasDonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.services.MetricasService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/incentivos-service")
public class MetricasController {
    private final MetricasService metricasService;

    public MetricasController(MetricasService metricasService) {
        this.metricasService = metricasService;
    }

    // consultas del donante
    @PreAuthorize(ReglasAcceso.PROPIO)
    @GetMapping("/incentivos/{id}/metricas")
    public MetricasDonanteResponse obtenerMetricas(@PathVariable Long id){
        return metricasService.buscarMetricas(id);
    }
}
