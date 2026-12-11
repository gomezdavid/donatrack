package ar.edu.utn.frba.ddsi.donaciones.jobs;
import ar.edu.utn.frba.ddsi.donaciones.services.AsignacionesService;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@AllArgsConstructor
@Component
public class MetricasBeneficiarioJob {

    AsignacionesService asignacionesService;
    @Scheduled(cron = "0 0 0 1 1,4,7,10 ?")
    public void actualizarMetricasTrimestrales() {
        asignacionesService.actualizarDonacionesTrimestrales();
    }

}
