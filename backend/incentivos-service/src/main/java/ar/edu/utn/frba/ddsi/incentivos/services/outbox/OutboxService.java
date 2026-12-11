package ar.edu.utn.frba.ddsi.incentivos.services.outbox;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox.EventoOutbox;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.EventosOutboxRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

// escribe los eventos en la tabla outbox_eventos. no publica nada: de eso se encarga el OutboxRelay
@Service
@RequiredArgsConstructor
public class OutboxService {
    private final EventosOutboxRepository repository;
    private final ObjectMapper mapper;

    // MANDATORY: el evento tiene que quedar en la misma transaccion que el cambio de negocio.
    // si alguien lo llama sin transaccion explota en vez de dejar un evento suelto (o un cambio sin aviso)
    @Transactional(propagation = Propagation.MANDATORY)
    public EventoOutbox registrar(TipoEventoOutbox tipo, Long destinatarioId, Object payload) {
        // el payload se serializa aca, asi el relay manda exactamente lo que se guardo
        String json = mapper.writeValueAsString(payload);
        return repository.save(EventoOutbox.nuevo(tipo, agregado(destinatarioId), json));
    }

    // todos los eventos de un mismo destinatario comparten agregado: sus mensajes salen en el orden en que se generaron
    public static String agregado(Long destinatarioId) {
        return "destinatario:" + destinatarioId;
    }
}
