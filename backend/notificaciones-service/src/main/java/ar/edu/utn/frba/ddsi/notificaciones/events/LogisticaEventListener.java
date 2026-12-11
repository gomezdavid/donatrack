package ar.edu.utn.frba.ddsi.notificaciones.events;


import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaNoSatisfactoriaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.EntregaRealizadaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.events.dto.InicioRutaEvent;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class LogisticaEventListener {

    private static final Logger log = LoggerFactory.getLogger(LogisticaEventListener.class);

    private final NotificacionesService notificacionService;

    public LogisticaEventListener(NotificacionesService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @RabbitListener(queues = "${donatrack.events.queues.inicio-ruta}")
    public void onInicioRuta(InicioRutaEvent event) {
        if (event == null) {
            log.warn("InicioRuta recibido vacio, se ignora.");
            return;
        }
        log.info("Procesando InicioRuta rutaId={}", event.rutaId());

        String mensaje = "Tu entrega está en camino. Seguila en: " + event.urlMapaInteractivo();

        event.entidadBeneficiariaIds().forEach(id -> enviar(id, mensaje));
        event.donanteIds().forEach(id -> enviar(id, mensaje));
    }

    @RabbitListener(queues = "${donatrack.events.queues.entrega-realizada}")
    public void onEntregaRealizada(EntregaRealizadaEvent event) {
        if (event == null) {
            log.warn("EntregaRealizada recibido vacio, se ignora.");
            return;
        }
        log.info("Procesando EntregaRealizada entregaId={} donacionId={}",
                event.entregaId(), event.entregaId());

        String comprobante = "Entrega realizada el " + event.fechaEntrega() +
                " por camión " + event.camionPatente();

        enviar(event.entidadBeneficiariaId(), comprobante);
        enviar(event.donanteId(), comprobante);
    }

    @RabbitListener(queues = "${donatrack.events.queues.entrega-no-satisfactoria}")
    public void onEntregaNoSatisfactoria(EntregaNoSatisfactoriaEvent event) {
        if (event == null) {
            log.warn("EntregaNoSatisfactoria recibido vacio, se ignora.");
            return;
        }
        log.info("Procesando EntregaNoSatisfactoria entregaId={} motivo={}",
                event.entregaId(), event.motivo());

        String mensaje = "La entrega no pudo concretarse. Motivo: " + event.motivo();

        enviar(event.entidadBeneficiariaId(), mensaje);
        enviar(event.donanteId(), mensaje);
        try {
            notificacionService.enviarAdmins(mensaje);
        } catch (RuntimeException e) {
            log.warn("No se pudo avisar a los administradores: {}", e.getMessage());
        }
    }

    // si un destinatario falla (por ejemplo no existe) los demas tienen que recibir el aviso igual
    private void enviar(Long destinatarioId, String mensaje) {
        if (destinatarioId == null) return;
        try {
            notificacionService.enviar(new NotificacionRequest(destinatarioId, mensaje));
        } catch (RuntimeException e) {
            log.warn("No se pudo notificar al destinatario {}: {}", destinatarioId, e.getMessage());
        }
    }
}