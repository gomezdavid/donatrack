package ar.edu.utn.frba.ddsi.donaciones.jobs;

import ar.edu.utn.frba.ddsi.donaciones.services.DonanteService;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// busca donantes que no donaron hace mas de 20 dias y los empuja a volver
@AllArgsConstructor
@Component
public class InactividadJob {
    private final DonanteService donanteService;

    private static final long UMBRAL_DIAS = 20;

    // diario, 8 AM, asi alcanzamos a la gente que arranca el dia
    @Scheduled(cron = "0 0 8 * * *")
    public void revisarInactividad() {
        donanteService.notificarInactivos(UMBRAL_DIAS);
    }
}
