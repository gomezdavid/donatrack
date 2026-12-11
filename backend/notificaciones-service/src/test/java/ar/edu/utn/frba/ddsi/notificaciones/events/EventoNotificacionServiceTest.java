package ar.edu.utn.frba.ddsi.notificaciones.events;

import ar.edu.utn.frba.ddsi.notificaciones.dto.DestinatarioRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.EventoInvalidoException;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Evento.EventoProcesado;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.EventosProcesadosRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.DestinatarioService;
import ar.edu.utn.frba.ddsi.notificaciones.services.NotificacionesService;
import ar.edu.utn.frba.ddsi.notificaciones.services.impl.EventoNotificacionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class EventoNotificacionServiceTest {

    // tal cual los arma el outbox de donaciones
    private static final String ALTA = """
            {"usuarioId":42,
             "contactos":[{"medioNotificacion":"EMAIL","identificador":"ana@mail.com"},
                          {"medioNotificacion":"SMS","identificador":"+5491155556666"}],
             "contactoPredeterminado":{"medioNotificacion":"EMAIL","identificador":"ana@mail.com"}}""";
    private static final String MENSAJE = """
            {"destinatarioId":42,"mensaje":"Completaste una mision","asunto":"¡Completaste una misión!"}""";

    private EventosProcesadosRepository procesados;
    private DestinatarioService destinatarioService;
    private NotificacionesService notificacionesService;
    private EventoNotificacionServiceImpl service;

    @BeforeEach
    void setUp() {
        procesados = mock(EventosProcesadosRepository.class);
        destinatarioService = mock(DestinatarioService.class);
        notificacionesService = mock(NotificacionesService.class);
        service = new EventoNotificacionServiceImpl(procesados, destinatarioService, notificacionesService,
                JsonMapper.builder().build());
    }

    @Test
    void elAltaDeDestinatarioSeMarcaProcesadaAntesDeCrearlo() {
        assertTrue(service.procesar("ev-1", "DESTINATARIO_REGISTRADO", "donaciones-service", ALTA));

        InOrder orden = inOrder(procesados, destinatarioService);
        ArgumentCaptor<EventoProcesado> marca = ArgumentCaptor.forClass(EventoProcesado.class);
        orden.verify(procesados).saveAndFlush(marca.capture());
        ArgumentCaptor<DestinatarioRequest> alta = ArgumentCaptor.forClass(DestinatarioRequest.class);
        orden.verify(destinatarioService).create(alta.capture());

        assertEquals("ev-1", marca.getValue().getEventoId());
        assertEquals("donaciones-service", marca.getValue().getOrigen());
        assertEquals(42L, alta.getValue().usuarioId());
        assertEquals(2, alta.getValue().contactos().size());
        assertEquals(MedioNotificacion.EMAIL, alta.getValue().contactoPredeterminado().medioNotificacion());
        verifyNoInteractions(notificacionesService);
    }

    @Test
    void elMensajeSeEnviaConSuAsunto() {
        assertTrue(service.procesar("ev-2", "NOTIFICACION_SOLICITADA", "incentivos-service", MENSAJE));

        ArgumentCaptor<NotificacionRequest> req = ArgumentCaptor.forClass(NotificacionRequest.class);
        verify(notificacionesService).enviar(req.capture());
        assertEquals(42L, req.getValue().destinatarioId());
        assertEquals("Completaste una mision", req.getValue().mensaje());
        assertEquals("¡Completaste una misión!", req.getValue().asunto());
    }

    @Test
    void unEventoRepetidoSeDescartaSinMandarNada() {
        when(procesados.existsById("ev-2")).thenReturn(true);

        assertFalse(service.procesar("ev-2", "NOTIFICACION_SOLICITADA", "donaciones-service", MENSAJE));

        verify(procesados, never()).saveAndFlush(any());
        verifyNoInteractions(notificacionesService, destinatarioService);
    }

    @Test
    void siElDestinatarioTodaviaNoExisteLaExcepcionSale() {
        // la tiene que ver el listener para reintentar; la transaccion deshace la marca de procesado
        when(notificacionesService.enviar(any()))
                .thenThrow(new ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException("el destinatario no es"));

        assertThrows(RuntimeException.class,
                () -> service.procesar("ev-3", "NOTIFICACION_SOLICITADA", "donaciones-service", MENSAJE));
    }

    @Test
    void unTipoDesconocidoEsInvalidoYNoSeMarca() {
        assertThrows(EventoInvalidoException.class,
                () -> service.procesar("ev-4", "OTRA_COSA", "donaciones-service", MENSAJE));
        verify(procesados, never()).saveAndFlush(any());
    }

    @Test
    void sinIdNoSePuedeDeduplicarYEsInvalido() {
        assertThrows(EventoInvalidoException.class,
                () -> service.procesar(null, "NOTIFICACION_SOLICITADA", "donaciones-service", MENSAJE));
        verifyNoInteractions(procesados);
    }

    @Test
    void unPayloadRotoEsInvalido() {
        assertThrows(EventoInvalidoException.class,
                () -> service.procesar("ev-5", "NOTIFICACION_SOLICITADA", "donaciones-service", "{no es json"));
        verifyNoInteractions(notificacionesService);
    }

    @Test
    void unMensajeSinDestinatarioEsInvalido() {
        assertThrows(EventoInvalidoException.class,
                () -> service.procesar("ev-6", "NOTIFICACION_SOLICITADA", "donaciones-service", "{\"mensaje\":\"hola\"}"));
        verifyNoInteractions(notificacionesService);
    }
}
