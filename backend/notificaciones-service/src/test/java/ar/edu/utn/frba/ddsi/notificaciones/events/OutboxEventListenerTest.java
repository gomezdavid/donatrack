package ar.edu.utn.frba.ddsi.notificaciones.events;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.EventoInvalidoException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.notificaciones.services.EventoNotificacionService;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.dao.DataAccessResourceFailureException;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class OutboxEventListenerTest {

    @Test
    void pasaAlServicioElIdElTipoElOrigenYElPayloadDelMensaje() {
        EventoNotificacionService servicio = mock(EventoNotificacionService.class);
        OutboxEventListener listener = new OutboxEventListener(servicio);

        listener.onEvento(mensaje("{\"destinatarioId\":1,\"mensaje\":\"hola\"}"));

        verify(servicio).procesar("ev-1", "NOTIFICACION_SOLICITADA", "donaciones-service",
                "{\"destinatarioId\":1,\"mensaje\":\"hola\"}");
    }

    @Test
    void siFallaElErrorSeRelanzaParaQueReintenteONoSePierda() {
        EventoNotificacionService servicio = mock(EventoNotificacionService.class);
        when(servicio.procesar(anyString(), anyString(), anyString(), anyString()))
                .thenThrow(new ResourceNotFoundException("el destinatario no es"));
        OutboxEventListener listener = new OutboxEventListener(servicio);

        assertThrows(ResourceNotFoundException.class, () -> listener.onEvento(mensaje("{}")));
    }

    @Test
    void seReintentaLoQuePuedeArreglarseSolo() {
        // el alta del destinatario puede estar llegando, o la base estar caida un rato
        assertTrue(OutboxEventListener.esReintentable(envuelta(new ResourceNotFoundException("el destinatario no es"))));
        assertTrue(OutboxEventListener.esReintentable(envuelta(new DataAccessResourceFailureException("sin conexion"))));
    }

    @Test
    void loInvalidoVaDirectoALaDlq() {
        assertFalse(OutboxEventListener.esReintentable(envuelta(new EventoInvalidoException("tipo desconocido"))));
        assertFalse(OutboxEventListener.esReintentable(envuelta(new BadRequestException("El mail no tiene un formato válido"))));
    }

    // asi llegan al reintento las excepciones del listener
    private Throwable envuelta(Throwable causa) {
        return new ListenerExecutionFailedException("fallo el listener", causa);
    }

    private Message mensaje(String body) {
        return MessageBuilder.withBody(body.getBytes(StandardCharsets.UTF_8))
                .setMessageId("ev-1")
                .setType("NOTIFICACION_SOLICITADA")
                .setAppId("donaciones-service")
                .build();
    }
}
