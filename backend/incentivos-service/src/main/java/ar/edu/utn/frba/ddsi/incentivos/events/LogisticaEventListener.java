package ar.edu.utn.frba.ddsi.incentivos.events;


import ar.edu.utn.frba.ddsi.incentivos.dto.EventoDonacionRequest;
import ar.edu.utn.frba.ddsi.incentivos.events.dto.EntregaRealizadaEvent;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.EstadoDonacion;
import ar.edu.utn.frba.ddsi.incentivos.services.DonanteService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class LogisticaEventListener {

    private static final Logger log = LoggerFactory.getLogger(LogisticaEventListener.class);

    private final DonanteService donanteService;

    public LogisticaEventListener(DonanteService donanteService) {
        this.donanteService = donanteService;
    }

    @RabbitListener(queues = "${donatrack.events.queues.entrega-realizada}")
    public void onEntregaRealizada(EntregaRealizadaEvent event) {
        if (event == null) {
            log.warn("EntregaRealizada recibido vacio, se ignora.");
            return;
        }
        log.info("Procesando EntregaRealizada para misiones, donanteId={} entregaId={}",
                event.donanteId(), event.entregaId());

        // el id de la entrega es el de la subdonacion. La categoria no viaja en el evento:
        // registrarEventoDonacion conserva la que llego cuando se asigno
        EventoDonacionRequest evento = new EventoDonacionRequest(
                event.entregaId(),
                event.fechaEntrega(),
                event.cantidad(),
                null,
                null,
                EstadoDonacion.Entregado,
                event.entidadBeneficiariaId()
        );

        donanteService.registrarEventoDonacion(event.donanteId(), evento);
    }
}
