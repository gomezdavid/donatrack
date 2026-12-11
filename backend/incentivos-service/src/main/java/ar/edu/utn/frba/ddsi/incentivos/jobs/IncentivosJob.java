package ar.edu.utn.frba.ddsi.incentivos.jobs;

import ar.edu.utn.frba.ddsi.incentivos.services.MisionService;
import lombok.AllArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// el ranking mensual ya no se calcula aca: lo dispara y calcula el workflow de n8n
// (cron del dia 1) y le devuelve el resultado a incentivos con POST /ranking/{periodo}
@AllArgsConstructor
@Component
public class IncentivosJob {

    private final MisionService misionService;

    // ultimo dia del mes a las 23:30, resetea rachas
    @Scheduled(cron = "0 30 23 28-31 * *")
    public void cierreMensual() {
        // ojo: como el cron dispara dia 28-31 lo limitamos verificando si es el ultimo
        java.time.LocalDate hoy = java.time.LocalDate.now();
        java.time.LocalDate ultimo = hoy.withDayOfMonth(hoy.lengthOfMonth());
        if (!hoy.equals(ultimo)) return;

        System.out.println("[IncentivosJob] cierre de mes " + hoy);
        misionService.chequearRachas();
    }
}
