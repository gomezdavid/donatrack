package ar.edu.utn.frba.ddsi.logistica.jobs;

import ar.edu.utn.frba.ddsi.logistica.services.PlanificacionService;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@AllArgsConstructor
@Component
public class PlanificacionJob {
    private final PlanificacionService planificacionService;

    @Scheduled(cron = "0 0 3 * * *")
    public void planificarRutas() {
        planificacionService.solicitarPlanificacion();
    }
}
