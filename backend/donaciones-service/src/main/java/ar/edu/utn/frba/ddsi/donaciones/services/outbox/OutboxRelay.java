package ar.edu.utn.frba.ddsi.donaciones.services.outbox;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EstadoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.EventosOutboxRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.PendienteOutbox;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

// lee los eventos pendientes del outbox, los publica en rabbit y los marca como enviados.
// garantiza al menos una entrega: si se cae entre que rabbit confirma y el commit, el evento
// sale de nuevo y notificaciones lo descarta por el id
@Service
public class OutboxRelay {
    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final EventosOutboxRepository repository;
    private final PublicadorOutbox publicador;
    private final int tamanoLote;
    private final int maxIntentos;
    private final Duration esperaBase;
    private final Duration esperaMaxima;
    private final int diasRetencion;

    public OutboxRelay(
            EventosOutboxRepository repository,
            PublicadorOutbox publicador,
            @Value("${donatrack.outbox.tamano-lote:100}") int tamanoLote,
            @Value("${donatrack.outbox.max-intentos:20}") int maxIntentos,
            @Value("${donatrack.outbox.espera-base-ms:2000}") long esperaBaseMs,
            @Value("${donatrack.outbox.espera-maxima-ms:300000}") long esperaMaximaMs,
            @Value("${donatrack.outbox.dias-retencion:7}") int diasRetencion
    ) {
        this.repository = repository;
        this.publicador = publicador;
        this.tamanoLote = tamanoLote;
        this.maxIntentos = maxIntentos;
        this.esperaBase = Duration.ofMillis(esperaBaseMs);
        this.esperaMaxima = Duration.ofMillis(esperaMaximaMs);
        this.diasRetencion = diasRetencion;
    }

    public int getTamanoLote() {
        return tamanoLote;
    }

    // una vuelta: toma un lote (bloqueado para las otras instancias hasta el commit) y lo publica en orden.
    // devuelve cuantos salieron
    @Transactional
    public int publicarPendientes() {
        List<EventoOutbox> lote = repository.tomarPendientes(
                EstadoEventoOutbox.PENDIENTE, LocalDateTime.now(), PageRequest.of(0, tamanoLote));
        if (lote.isEmpty()) return 0;

        Map<String, List<Long>> pendientesPorAgregado = pendientesPorAgregado(lote);
        Set<Long> enviados = new HashSet<>();
        int publicados = 0;

        for (EventoOutbox evento : lote) {
            // si antes hay otro evento del mismo destinatario sin salir (esperando reintento, o tomado
            // por otra instancia) este espera: el alta del destinatario siempre llega antes que sus mensajes
            if (tieneAnterioresSinEnviar(evento, pendientesPorAgregado, enviados)) {
                log.debug("Outbox: el evento {} espera a uno anterior de {}", evento.getId(), evento.getAgregado());
                continue;
            }

            try {
                publicador.publicar(evento);
                evento.marcarEnviado(LocalDateTime.now());
                enviados.add(evento.getId());
                publicados++;
            } catch (RuntimeException e) {
                registrarFallo(evento, e);
                // casi siempre es rabbit caido o sin la cola: los demas fallarian igual, cortamos el lote
                // y siguen pendientes (sin sumar intentos) para la proxima vuelta
                break;
            }
        }

        if (publicados > 0)
            log.info("Outbox: se publicaron {} de {} eventos tomados", publicados, lote.size());
        return publicados;
    }

    // los enviados ya no hacen falta; los FALLIDO no se borran, quedan para revisarlos
    @Transactional
    public int limpiarEnviados() {
        int borrados = repository.borrarEnviadosAntesDe(
                EstadoEventoOutbox.ENVIADO, LocalDateTime.now().minusDays(diasRetencion));
        long fallidos = repository.countByEstado(EstadoEventoOutbox.FALLIDO);
        if (fallidos > 0)
            log.warn("Outbox: hay {} eventos FALLIDO esperando revision manual (ver documentacion/outbox.md)", fallidos);
        return borrados;
    }

    private void registrarFallo(EventoOutbox evento, RuntimeException e) {
        String error = e.getClass().getSimpleName() + ": " + e.getMessage();
        evento.registrarFallo(error, LocalDateTime.now(), maxIntentos, esperaBase, esperaMaxima);
        if (evento.fallido())
            log.error("Outbox: el evento {} ({} de {}) quedo FALLIDO despues de {} intentos: {}",
                    evento.getId(), evento.getTipo(), evento.getAgregado(), evento.getIntentos(), error);
        else
            log.warn("Outbox: no se pudo publicar el evento {} ({} de {}), intento {} de {}, reintenta a las {}: {}",
                    evento.getId(), evento.getTipo(), evento.getAgregado(), evento.getIntentos(), maxIntentos,
                    evento.getProximoIntento(), error);
    }

    private Map<String, List<Long>> pendientesPorAgregado(List<EventoOutbox> lote) {
        Set<String> agregados = lote.stream().map(EventoOutbox::getAgregado).collect(Collectors.toSet());
        Long hastaId = lote.getLast().getId();
        return repository.findPendientesDeAgregados(EstadoEventoOutbox.PENDIENTE, agregados, hastaId).stream()
                .collect(Collectors.groupingBy(PendienteOutbox::agregado,
                        Collectors.mapping(PendienteOutbox::id, Collectors.toList())));
    }

    private boolean tieneAnterioresSinEnviar(EventoOutbox evento, Map<String, List<Long>> pendientesPorAgregado,
                                             Set<Long> enviados) {
        return pendientesPorAgregado.getOrDefault(evento.getAgregado(), List.of()).stream()
                .anyMatch(id -> id < evento.getId() && !enviados.contains(id));
    }
}
