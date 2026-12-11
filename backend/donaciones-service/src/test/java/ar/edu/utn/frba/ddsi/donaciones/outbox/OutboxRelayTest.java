package ar.edu.utn.frba.ddsi.donaciones.outbox;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EstadoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.EventosOutboxRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.PendienteOutbox;
import ar.edu.utn.frba.ddsi.donaciones.services.outbox.OutboxRelay;
import ar.edu.utn.frba.ddsi.donaciones.services.outbox.PublicacionFallidaException;
import ar.edu.utn.frba.ddsi.donaciones.services.outbox.PublicadorOutbox;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class OutboxRelayTest {

    private static final int MAX_INTENTOS = 3;

    private EventosOutboxRepository repository;
    private PublicadorOutbox publicador;
    private OutboxRelay relay;

    @BeforeEach
    void setUp() {
        repository = mock(EventosOutboxRepository.class);
        publicador = mock(PublicadorOutbox.class);
        // espera base 2s y maxima 10s
        relay = new OutboxRelay(repository, publicador, 50, MAX_INTENTOS, 2_000, 10_000, 7);
    }

    @Test
    void sinPendientesNoPublicaNada() {
        when(repository.tomarPendientes(any(), any(), any())).thenReturn(List.of());

        assertEquals(0, relay.publicarPendientes());
        verifyNoInteractions(publicador);
    }

    @Test
    void publicaElLoteEnOrdenYLoMarcaEnviado() {
        EventoOutbox alta    = evento(1L, TipoEventoOutbox.DESTINATARIO_REGISTRADO, 10L);
        EventoOutbox mensaje = evento(2L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 10L);
        EventoOutbox otro    = evento(3L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 20L);
        lote(List.of(alta, mensaje, otro), alta, mensaje, otro);

        assertEquals(3, relay.publicarPendientes());

        InOrder orden = inOrder(publicador);
        orden.verify(publicador).publicar(alta);
        orden.verify(publicador).publicar(mensaje);
        orden.verify(publicador).publicar(otro);
        List.of(alta, mensaje, otro).forEach(e -> {
            assertEquals(EstadoEventoOutbox.ENVIADO, e.getEstado());
            assertNotNull(e.getFechaEnvio());
        });
    }

    @Test
    void siRabbitFallaRegistraElIntentoYCortaElLote() {
        EventoOutbox primero = evento(1L, TipoEventoOutbox.DESTINATARIO_REGISTRADO, 10L);
        EventoOutbox segundo = evento(2L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 20L);
        lote(List.of(primero, segundo), primero, segundo);
        doThrow(new PublicacionFallidaException("rabbit no confirmo el evento en 5000 ms"))
                .when(publicador).publicar(primero);

        LocalDateTime antes = LocalDateTime.now();
        assertEquals(0, relay.publicarPendientes());

        // el que fallo suma un intento, guarda el error y espera la base (2s) para el proximo
        assertEquals(EstadoEventoOutbox.PENDIENTE, primero.getEstado());
        assertEquals(1, primero.getIntentos());
        assertTrue(primero.getUltimoError().contains("no confirmo"));
        assertFalse(primero.getProximoIntento().isBefore(antes.plusSeconds(2)));

        // el resto ni se intenta: sigue pendiente y sin intentos
        verify(publicador, never()).publicar(segundo);
        assertEquals(EstadoEventoOutbox.PENDIENTE, segundo.getEstado());
        assertEquals(0, segundo.getIntentos());
    }

    @Test
    void unMensajeNoSaleAntesQueElAltaDeSuDestinatario() {
        // el alta (id 4) fallo antes y esta esperando su reintento, por eso no vino en el lote
        EventoOutbox mensaje = evento(5L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 10L);
        EventoOutbox deOtro  = evento(6L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 20L);
        when(repository.tomarPendientes(eq(EstadoEventoOutbox.PENDIENTE), any(), any()))
                .thenReturn(List.of(mensaje, deOtro));
        when(repository.findPendientesDeAgregados(eq(EstadoEventoOutbox.PENDIENTE), anyCollection(), eq(6L)))
                .thenReturn(List.of(
                        new PendienteOutbox("destinatario:10", 4L),
                        new PendienteOutbox("destinatario:10", 5L),
                        new PendienteOutbox("destinatario:20", 6L)));

        assertEquals(1, relay.publicarPendientes());

        verify(publicador, never()).publicar(mensaje);
        verify(publicador).publicar(deOtro);
        assertEquals(EstadoEventoOutbox.PENDIENTE, mensaje.getEstado());
        assertEquals(0, mensaje.getIntentos());
        assertEquals(EstadoEventoOutbox.ENVIADO, deOtro.getEstado());
    }

    @Test
    void siElAltaFallaEnElMismoLoteSusMensajesEsperan() {
        EventoOutbox alta    = evento(1L, TipoEventoOutbox.DESTINATARIO_REGISTRADO, 10L);
        EventoOutbox mensaje = evento(2L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 10L);
        lote(List.of(alta, mensaje), alta, mensaje);
        doThrow(new PublicacionFallidaException("ninguna cola recibio el evento")).when(publicador).publicar(alta);

        relay.publicarPendientes();

        verify(publicador, never()).publicar(mensaje);
        assertEquals(EstadoEventoOutbox.PENDIENTE, mensaje.getEstado());
    }

    @Test
    void alAgotarLosIntentosQuedaFallidoYNoSeReintenta() {
        EventoOutbox evento = evento(1L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 10L);
        evento.setIntentos(MAX_INTENTOS - 1);
        lote(List.of(evento), evento);
        doThrow(new PublicacionFallidaException("rabbit rechazo el evento")).when(publicador).publicar(evento);

        relay.publicarPendientes();

        assertEquals(EstadoEventoOutbox.FALLIDO, evento.getEstado());
        assertEquals(MAX_INTENTOS, evento.getIntentos());
        assertTrue(evento.fallido());
    }

    @Test
    void laEsperaEntreIntentosEsExponencialConTope() {
        EventoOutbox evento = evento(1L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 10L);
        LocalDateTime ahora = LocalDateTime.of(2026, 12, 1, 10, 0);
        Duration base = Duration.ofSeconds(2);
        Duration maxima = Duration.ofSeconds(10);

        evento.registrarFallo("error", ahora, 100, base, maxima);
        assertEquals(ahora.plusSeconds(2), evento.getProximoIntento());
        evento.registrarFallo("error", ahora, 100, base, maxima);
        assertEquals(ahora.plusSeconds(4), evento.getProximoIntento());
        evento.registrarFallo("error", ahora, 100, base, maxima);
        assertEquals(ahora.plusSeconds(8), evento.getProximoIntento());
        evento.registrarFallo("error", ahora, 100, base, maxima);
        assertEquals(ahora.plusSeconds(10), evento.getProximoIntento());
        assertEquals(4, evento.getIntentos());
    }

    @Test
    void elErrorLargoSeRecortaParaQueEntreEnLaColumna() {
        EventoOutbox evento = evento(1L, TipoEventoOutbox.NOTIFICACION_SOLICITADA, 10L);
        evento.registrarFallo("x".repeat(5000), LocalDateTime.now(), 100, Duration.ofSeconds(1), Duration.ofSeconds(1));
        assertEquals(1000, evento.getUltimoError().length());
    }

    /* ---- utils ---- */

    private EventoOutbox evento(Long id, TipoEventoOutbox tipo, Long destinatarioId) {
        EventoOutbox evento = EventoOutbox.nuevo(tipo, "destinatario:" + destinatarioId, "{}");
        evento.setId(id);
        return evento;
    }

    // el lote que devuelve el SELECT ... FOR UPDATE SKIP LOCKED y, como pendientes de cada agregado, los mismos eventos
    private void lote(List<EventoOutbox> tomados, EventoOutbox... pendientes) {
        when(repository.tomarPendientes(eq(EstadoEventoOutbox.PENDIENTE), any(), any())).thenReturn(tomados);
        when(repository.findPendientesDeAgregados(eq(EstadoEventoOutbox.PENDIENTE), anyCollection(), anyLong()))
                .thenReturn(java.util.Arrays.stream(pendientes)
                        .map(e -> new PendienteOutbox(e.getAgregado(), e.getId()))
                        .toList());
    }
}
