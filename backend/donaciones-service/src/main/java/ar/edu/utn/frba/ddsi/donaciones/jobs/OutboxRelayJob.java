package ar.edu.utn.frba.ddsi.donaciones.jobs;

import ar.edu.utn.frba.ddsi.donaciones.services.outbox.OutboxRelay;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

// saca los eventos del outbox hacia rabbit cada pocos segundos (ver documentacion/outbox.md).
// se puede apagar con donatrack.outbox.relay-habilitado=false (los tests lo apagan: no hay rabbit)
@RequiredArgsConstructor
@Component
@ConditionalOnProperty(name = "donatrack.outbox.relay-habilitado", havingValue = "true", matchIfMissing = true)
public class OutboxRelayJob {
    private static final Logger log = LoggerFactory.getLogger(OutboxRelayJob.class);

    private final OutboxRelay relay;

    // fixedDelay: la proxima vuelta arranca cuando termina la anterior, nunca se pisan.
    // si el lote salio lleno se sigue en el momento (ej: despues de importar un csv grande)
    @Scheduled(fixedDelayString = "${donatrack.outbox.intervalo-ms:2000}",
               initialDelayString = "${donatrack.outbox.demora-inicial-ms:5000}")
    public void publicarPendientes() {
        try {
            int publicados;
            do {
                publicados = relay.publicarPendientes();
            } while (publicados == relay.getTamanoLote());
        } catch (RuntimeException e) {
            // por ejemplo la base caida: los eventos siguen en la tabla y se reintenta en la proxima vuelta
            log.error("Outbox: fallo la vuelta del relay, se reintenta en la proxima: {}", e.getMessage(), e);
        }
    }

    // todos los dias a las 3:30, cuando no hay movimiento
    @Scheduled(cron = "0 30 3 * * *")
    public void limpiarEnviados() {
        int borrados = relay.limpiarEnviados();
        log.info("Outbox: se borraron {} eventos ya enviados", borrados);
    }
}
