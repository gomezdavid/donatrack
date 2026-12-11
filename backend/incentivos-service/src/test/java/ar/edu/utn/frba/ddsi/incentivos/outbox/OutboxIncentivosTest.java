package ar.edu.utn.frba.ddsi.incentivos.outbox;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox.EstadoEventoOutbox;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox.EventoOutbox;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.EventosOutboxRepository;
import ar.edu.utn.frba.ddsi.incentivos.models.repositories.PendienteOutbox;
import ar.edu.utn.frba.ddsi.incentivos.services.clients.NotificacionClient;
import ar.edu.utn.frba.ddsi.incentivos.services.outbox.OutboxRelay;
import ar.edu.utn.frba.ddsi.incentivos.services.outbox.OutboxService;
import ar.edu.utn.frba.ddsi.incentivos.services.outbox.PublicacionFallidaException;
import ar.edu.utn.frba.ddsi.incentivos.services.outbox.PublicadorOutbox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class OutboxIncentivosTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();
    private EventosOutboxRepository repository;
    private PublicadorOutbox publicador;
    private OutboxRelay relay;

    @BeforeEach
    void setUp() {
        repository = mock(EventosOutboxRepository.class);
        publicador = mock(PublicadorOutbox.class);
        relay = new OutboxRelay(repository, publicador, 50, 5, 2_000, 10_000, 7);
    }

    @Test
    void elAvisoDeMisionQuedaEnElOutboxConAsunto() {
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        NotificacionClient client = new NotificacionClient(new OutboxService(repository, mapper));

        client.enviar(42L, "¡Completaste una misión!", "Felicitaciones");

        ArgumentCaptor<EventoOutbox> captor = ArgumentCaptor.forClass(EventoOutbox.class);
        verify(repository).save(captor.capture());
        EventoOutbox evento = captor.getValue();
        assertEquals(TipoEventoOutbox.NOTIFICACION_SOLICITADA, evento.getTipo());
        assertEquals("destinatario:42", evento.getAgregado());
        JsonNode json = mapper.readTree(evento.getPayload());
        assertEquals(42L, json.get("destinatarioId").asLong());
        assertEquals("¡Completaste una misión!", json.get("asunto").asString());
        assertEquals("Felicitaciones", json.get("mensaje").asString());
    }

    @Test
    void elRelayPublicaLosPendientesYLosMarcaEnviados() {
        EventoOutbox uno = evento(1L, 42L);
        EventoOutbox dos = evento(2L, 42L);
        lote(uno, dos);

        assertEquals(2, relay.publicarPendientes());

        verify(publicador).publicar(uno);
        verify(publicador).publicar(dos);
        assertEquals(EstadoEventoOutbox.ENVIADO, uno.getEstado());
        assertEquals(EstadoEventoOutbox.ENVIADO, dos.getEstado());
    }

    @Test
    void siRabbitFallaElAvisoQuedaPendienteConElError() {
        EventoOutbox uno = evento(1L, 42L);
        lote(uno);
        doThrow(new PublicacionFallidaException("rabbit no confirmo el evento en 5000 ms")).when(publicador).publicar(uno);

        assertEquals(0, relay.publicarPendientes());

        assertEquals(EstadoEventoOutbox.PENDIENTE, uno.getEstado());
        assertEquals(1, uno.getIntentos());
        assertNotNull(uno.getUltimoError());
    }

    private EventoOutbox evento(Long id, Long destinatarioId) {
        EventoOutbox evento = EventoOutbox.nuevo(TipoEventoOutbox.NOTIFICACION_SOLICITADA,
                OutboxService.agregado(destinatarioId), "{}");
        evento.setId(id);
        return evento;
    }

    private void lote(EventoOutbox... eventos) {
        when(repository.tomarPendientes(eq(EstadoEventoOutbox.PENDIENTE), any(), any())).thenReturn(List.of(eventos));
        when(repository.findPendientesDeAgregados(eq(EstadoEventoOutbox.PENDIENTE), anyCollection(), anyLong()))
                .thenReturn(java.util.Arrays.stream(eventos).map(e -> new PendienteOutbox(e.getAgregado(), e.getId())).toList());
    }
}
