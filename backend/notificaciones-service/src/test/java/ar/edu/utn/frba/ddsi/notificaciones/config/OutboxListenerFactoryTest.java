package ar.edu.utn.frba.ddsi.notificaciones.config;

import ar.edu.utn.frba.ddsi.notificaciones.exceptions.EventoInvalidoException;
import ar.edu.utn.frba.ddsi.notificaciones.exceptions.ResourceNotFoundException;
import com.rabbitmq.client.Channel;
import org.aopalliance.intercept.MethodInterceptor;
import org.aopalliance.intercept.MethodInvocation;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.support.ListenerExecutionFailedException;
import org.springframework.boot.amqp.autoconfigure.RabbitProperties;
import org.springframework.boot.amqp.autoconfigure.SimpleRabbitListenerContainerFactoryConfigurer;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

// el reintento y el paso a la dlq del listener del outbox, sin levantar rabbit: se arma la
// fabrica real y se ejecuta su advice con un listener que siempre falla
public class OutboxListenerFactoryTest {

    private static final long MAX_REINTENTOS = 2;

    @Test
    void unErrorPasajeroSeReintentaYAlAgotarseVaALaDlq() throws Throwable {
        MethodInvocation invocacion = invocacionQueFalla(new ResourceNotFoundException("el destinatario no es"));

        Throwable error = assertThrows(Throwable.class, () -> advice().invoke(invocacion));

        // el intento original mas los reintentos
        verify(invocacion, times((int) MAX_REINTENTOS + 1)).proceed();
        assertTrue(rechazaSinReencolar(error), "al agotar los reintentos se rechaza sin reencolar (dlq)");
    }

    @Test
    void unEventoInvalidoNoSeReintentaYVaDirectoALaDlq() throws Throwable {
        MethodInvocation invocacion = invocacionQueFalla(new EventoInvalidoException("tipo de evento desconocido"));

        Throwable error = assertThrows(Throwable.class, () -> advice().invoke(invocacion));

        verify(invocacion, times(1)).proceed();
        assertTrue(rechazaSinReencolar(error));
    }

    private MethodInterceptor advice() {
        SimpleRabbitListenerContainerFactory factory = new RabbitMQConfig().outboxListenerFactory(
                new SimpleRabbitListenerContainerFactoryConfigurer(new RabbitProperties()),
                mock(ConnectionFactory.class),
                MAX_REINTENTOS, 1, 1.0, 5);
        assertEquals(1, factory.getAdviceChain().length);
        return (MethodInterceptor) factory.getAdviceChain()[0];
    }

    // asi llama el contenedor al listener: invokeListener(channel, message)
    private MethodInvocation invocacionQueFalla(RuntimeException causa) throws Throwable {
        Message mensaje = MessageBuilder.withBody("{}".getBytes())
                .setMessageId("ev-1").setType("NOTIFICACION_SOLICITADA").setAppId("donaciones-service").build();
        MethodInvocation invocacion = mock(MethodInvocation.class);
        when(invocacion.getArguments()).thenReturn(new Object[]{mock(Channel.class), mensaje});
        when(invocacion.proceed()).thenThrow(new ListenerExecutionFailedException("fallo el listener", causa, mensaje));
        return invocacion;
    }

    private boolean rechazaSinReencolar(Throwable error) {
        for (Throwable t = error; t != null; t = t.getCause())
            if (t instanceof AmqpRejectAndDontRequeueException) return true;
        return false;
    }
}
