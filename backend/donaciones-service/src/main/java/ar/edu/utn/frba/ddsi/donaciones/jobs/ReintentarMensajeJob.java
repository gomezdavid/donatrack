package ar.edu.utn.frba.ddsi.donaciones.jobs;


import ar.edu.utn.frba.ddsi.donaciones.services.clients.IncentivoClient;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;


// los avisos a notificaciones ya no pasan por aca: salen por el outbox (OutboxRelayJob)
@AllArgsConstructor
@Component
public class ReintentarMensajeJob {
    private final IncentivoClient    incentivoClient;

    // cada 10 minutos: si incentivos arranca despues que donaciones, o se cae un rato,
    // lo pendiente sale solo sin esperar a la medianoche
    @Scheduled(cron = "0 */10 * * * *")
    public void correrAsignacionDiaria() {
        incentivoClient.reintentarFallidos();
    }
}
