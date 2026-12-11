package ar.edu.utn.frba.ddsi.logistica.jobs;

import ar.edu.utn.frba.ddsi.logistica.services.clients.DonacionesClient;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@AllArgsConstructor
@Component
public class ReintentarJob {
    private final DonacionesClient donacionesClient;
    @Scheduled(cron = "0 0 22 * * *")
    public void ReintentarMensajes() {
        donacionesClient.reintentarFallidos();
    }
}
