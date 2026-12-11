package ar.edu.utn.frba.ddsi.logistica.jobs;

import ar.edu.utn.frba.ddsi.logistica.services.EntregaService;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@AllArgsConstructor
@Component
public class GetEntregasJob {
    private final EntregaService entregaService;

    @Scheduled(cron = "0 0 0 * * *")
    public void planificarRutas() {
        entregaService.getLastSubDonacionesAsignadas();
    }
}
