package ar.edu.utn.frba.ddsi.donaciones.outbox;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EstadoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.TipoContacto;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.EventosOutboxRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.NotificacionClient;
import ar.edu.utn.frba.ddsi.donaciones.services.outbox.OutboxService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// el payload que se guarda en el outbox es el contrato con notificaciones: tiene que tener el
// formato de su DestinatarioRequest y de su NotificacionRequest
public class NotificacionClientOutboxTest {

    private final ObjectMapper mapper = JsonMapper.builder().build();
    private EventosOutboxRepository repository;
    private NotificacionClient client;

    @BeforeEach
    void setUp() {
        repository = mock(EventosOutboxRepository.class);
        when(repository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        client = new NotificacionClient(new OutboxService(repository, mapper));
        ReflectionTestUtils.setField(client, "clienteWebUrl", "http://localhost:8084");
    }

    @Test
    void elAltaDelDestinatarioQuedaEnElOutboxConElFormatoDeNotificaciones() {
        Usuario usuario = Usuario.builder().id(42L).username("ana@mail.com").build();

        client.NuevoDestinatario(usuario, List.of(
                new ContactoDTO(TipoContacto.EMAIL, "ana@mail.com"),
                new ContactoDTO(TipoContacto.SMS, "+5491155556666")));

        EventoOutbox evento = guardado();
        assertEquals(TipoEventoOutbox.DESTINATARIO_REGISTRADO, evento.getTipo());
        assertEquals("destinatario:42", evento.getAgregado());
        assertEquals(EstadoEventoOutbox.PENDIENTE, evento.getEstado());
        assertNotNull(evento.getEventoId());

        JsonNode json = mapper.readTree(evento.getPayload());
        assertEquals(42L, json.get("usuarioId").asLong());
        assertEquals(2, json.get("contactos").size());
        assertEquals("EMAIL", json.get("contactos").get(0).get("medioNotificacion").asString());
        assertEquals("ana@mail.com", json.get("contactos").get(0).get("identificador").asString());
        // el primero queda como predeterminado
        assertEquals("EMAIL", json.get("contactoPredeterminado").get("medioNotificacion").asString());
    }

    @Test
    void lasCredencialesSalenComoMensajeConAsuntoParaElMismoAgregado() {
        Usuario usuario = Usuario.builder().id(42L).username("ana@mail.com").contrasena("abc123").build();
        Donante donante = Donante.builder().mail("ana@mail.com").usuario(usuario).build();

        client.NotificarCredencialesTemporales(donante);

        EventoOutbox evento = guardado();
        assertEquals(TipoEventoOutbox.NOTIFICACION_SOLICITADA, evento.getTipo());
        // mismo agregado que el alta: el relay no lo publica antes que ella
        assertEquals("destinatario:42", evento.getAgregado());

        JsonNode json = mapper.readTree(evento.getPayload());
        assertEquals(42L, json.get("destinatarioId").asLong());
        assertEquals("Bienvenido a DonaTrack", json.get("asunto").asString());
        assertTrue(json.get("mensaje").asString().contains("abc123"));
    }

    @Test
    void elAvisoDeInactividadUsaElIdDelDonanteAunqueNoTengaUsuarioCargado() {
        Donante donante = Donante.builder().ultimaDonacionRealizada(LocalDate.now().minusDays(30)).build();
        donante.setId(7L);

        client.NotificarInactividad(donante);

        EventoOutbox evento = guardado();
        assertEquals("destinatario:7", evento.getAgregado());
        assertTrue(mapper.readTree(evento.getPayload()).get("mensaje").asString().contains("30 días"));
    }

    @Test
    void elOutboxExigeUnaTransaccionAbierta() throws NoSuchMethodException {
        Transactional tx = OutboxService.class
                .getMethod("registrar", TipoEventoOutbox.class, Long.class, Object.class)
                .getAnnotation(Transactional.class);
        assertNotNull(tx);
        assertEquals(Propagation.MANDATORY, tx.propagation());
    }

    private EventoOutbox guardado() {
        ArgumentCaptor<EventoOutbox> captor = ArgumentCaptor.forClass(EventoOutbox.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }
}
