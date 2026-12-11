package ar.edu.utn.frba.ddsi.logistica.events;


import ar.edu.utn.frba.ddsi.logistica.events.dto.EntregaNoSatisfactoriaEvent;
import ar.edu.utn.frba.ddsi.logistica.events.dto.EntregaRealizadaEvent;
import ar.edu.utn.frba.ddsi.logistica.events.dto.InicioRutaEvent;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
public class LogisticaEventPublisher {

    // donde entra el usuario (el cliente web): el link de la notificacion apunta ahi
    @Value("${donatrack.cliente-web.url:http://localhost:8084}")
    private String clienteWebUrl;

    private static final org.slf4j.Logger log = LoggerFactory.getLogger(LogisticaEventPublisher.class);

    private final RabbitTemplate rabbitTemplate;
    private final String exchange;
    private final String routingKeyInicioRuta;
    private final String routingKeyEntregaRealizada;
    private final String routingKeyEntregaNoSatisfactoria;

    public LogisticaEventPublisher(
            RabbitTemplate rabbitTemplate,
            @Value("${donatrack.events.exchange}") String exchange,
            @Value("${donatrack.events.routing-keys.inicio-ruta}") String routingKeyInicioRuta,
            @Value("${donatrack.events.routing-keys.entrega-realizada}") String routingKeyEntregaRealizada,
            @Value("${donatrack.events.routing-keys.entrega-no-satisfactoria}") String routingKeyEntregaNoSatisfactoria
    ) {
        this.rabbitTemplate = rabbitTemplate;
        this.exchange = exchange;
        this.routingKeyInicioRuta = routingKeyInicioRuta;
        this.routingKeyEntregaRealizada = routingKeyEntregaRealizada;
        this.routingKeyEntregaNoSatisfactoria = routingKeyEntregaNoSatisfactoria;
    }

    public void publicarInicioRuta(Ruta ruta) {
        InicioRutaEvent event = toInicioRutaEvent(ruta);
        try {
            rabbitTemplate.convertAndSend(exchange, routingKeyInicioRuta, event);
            log.info("Evento InicioRuta publicado: rutaId={}", event.rutaId());
        } catch (AmqpException ex) {
            log.error("Error publicando InicioRuta para rutaId={}: {}", event.rutaId(), ex.getMessage(), ex);
        }
    }

    public void publicarEntregaRealizada(Entrega entrega, String camionPatente) {
        EntregaRealizadaEvent event = toEntregaRealizadaEvent(entrega, camionPatente);
        try {
            rabbitTemplate.convertAndSend(exchange, routingKeyEntregaRealizada, event);
            log.info("Evento EntregaRealizada publicado: entregaId={} donacionId={}",
                    event.entregaId(), event.entregaId());
        } catch (AmqpException ex) {
            log.error("Error publicando EntregaRealizada para entregaId={}: {}",
                    event.entregaId(), ex.getMessage(), ex);
        }
    }

    public void publicarEntregaNoSatisfactoria(Entrega entrega, String motivo, boolean replanificable) {
        EntregaNoSatisfactoriaEvent event = toEntregaNoSatisfactoriaEvent(entrega, motivo, replanificable);
        try {
            rabbitTemplate.convertAndSend(exchange, routingKeyEntregaNoSatisfactoria, event);
            log.info("Evento EntregaNoSatisfactoria publicado: entregaId={} motivo={}",
                    event.entregaId(), event.motivo());
        } catch (AmqpException ex) {
            log.error("Error publicando EntregaNoSatisfactoria para entregaId={}: {}",
                    event.entregaId(), ex.getMessage(), ex);
        }
    }

    private InicioRutaEvent toInicioRutaEvent(Ruta ruta) {
        return new InicioRutaEvent(
                ruta.getId(),
                ruta.getDestinos().stream().map(Destino::getEntrega).map(Entrega::getBeneficiarioId).toList(),
                ruta.getDestinos().stream().map(Destino::getEntrega).map(Entrega::getDonanteId).toList(),
                // lleva al mapa de seguimiento de quien la abre (pasando por el login si hace falta)
                clienteWebUrl + "/acceso/seguimiento"
        );
    }

    private EntregaRealizadaEvent toEntregaRealizadaEvent(Entrega entrega, String camionPatente) {
        return new EntregaRealizadaEvent(
                entrega.getId(),
                entrega.getBeneficiarioId(),
                entrega.getDonanteId(),
                LocalDateTime.now(),
                camionPatente,
                entrega.getCantidad()
        );
    }

    private EntregaNoSatisfactoriaEvent toEntregaNoSatisfactoriaEvent(
            Entrega entrega, String motivo, boolean replanificable) {
        return new EntregaNoSatisfactoriaEvent(
                entrega.getId(),
                entrega.getBeneficiarioId(),
                entrega.getDonanteId(),
                motivo,
                replanificable
        );
    }
}