package ar.edu.utn.frba.ddsi.donaciones.jobs;

import ar.edu.utn.frba.ddsi.donaciones.services.NecesidadService;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@AllArgsConstructor
@Component
public class VencimientoJob {
    private final NecesidadService necesidadService;
    @Scheduled(cron = "0 0 4 * * *")
    public void correrAsignacionDiaria() {
        necesidadService.reiniciarVencidas();
    }
}
