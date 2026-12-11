package ar.edu.utn.frba.ddsi.donaciones.jobs;

import ar.edu.utn.frba.ddsi.donaciones.services.AsignacionesService;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@AllArgsConstructor
@Component
public class AsignacionesJob {
    private final AsignacionesService asignacionesService;
    @Scheduled(cron = "0 0 3 * * *")
    public void correrAsignacionDiaria() {
        asignacionesService.realizarMatchmaking();
    }
}
