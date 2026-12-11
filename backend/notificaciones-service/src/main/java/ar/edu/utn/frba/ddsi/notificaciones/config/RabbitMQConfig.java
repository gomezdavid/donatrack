package ar.edu.utn.frba.ddsi.notificaciones.config;


import ar.edu.utn.frba.ddsi.notificaciones.events.OutboxEventListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.config.RetryInterceptorBuilder;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.retry.MessageRecoverer;
import org.springframework.amqp.rabbit.retry.RejectAndDontRequeueRecoverer;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.amqp.autoconfigure.SimpleRabbitListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.retry.RetryPolicy;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableRabbit
public class RabbitMQConfig {

    private static final Logger log = LoggerFactory.getLogger(RabbitMQConfig.class);

    @Value("${donatrack.events.exchange}")
    private String eventosExchangeName;

    @Value("${donatrack.events.routing-keys.inicio-ruta}")
    private String inicioRutaRoutingKey;
    @Value("${donatrack.events.routing-keys.entrega-realizada}")
    private String entregaRealizadaRoutingKey;
    @Value("${donatrack.events.routing-keys.entrega-no-satisfactoria}")
    private String entregaNoSatisfactoriaRoutingKey;

    @Value("${donatrack.events.queues.inicio-ruta}")
    private String inicioRutaQueueName;
    @Value("${donatrack.events.queues.entrega-realizada}")
    private String entregaRealizadaQueueName;
    @Value("${donatrack.events.queues.entrega-no-satisfactoria}")
    private String entregaNoSatisfactoriaQueueName;

    @Bean
    public DirectExchange eventosExchange() {
        return new DirectExchange(eventosExchangeName, true, false);
    }

    @Bean
    public Queue inicioRutaQueue() {
        return QueueBuilder.durable(inicioRutaQueueName).build();
    }

    @Bean
    public Queue entregaRealizadaQueue() {
        return QueueBuilder.durable(entregaRealizadaQueueName).build();
    }

    @Bean
    public Queue entregaNoSatisfactoriaQueue() {
        return QueueBuilder.durable(entregaNoSatisfactoriaQueueName).build();
    }

    @Bean
    public Binding inicioRutaBinding(Queue inicioRutaQueue, DirectExchange eventosExchange) {
        return BindingBuilder.bind(inicioRutaQueue).to(eventosExchange).with(inicioRutaRoutingKey);
    }

    @Bean
    public Binding entregaRealizadaBinding(Queue entregaRealizadaQueue, DirectExchange eventosExchange) {
        return BindingBuilder.bind(entregaRealizadaQueue).to(eventosExchange).with(entregaRealizadaRoutingKey);
    }

    @Bean
    public Binding entregaNoSatisfactoriaBinding(Queue entregaNoSatisfactoriaQueue, DirectExchange eventosExchange) {
        return BindingBuilder.bind(entregaNoSatisfactoriaQueue).to(eventosExchange).with(entregaNoSatisfactoriaRoutingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    /* ---- eventos de los outbox de donaciones e incentivos (ver documentacion/outbox.md) ---- */

    // una sola cola para los dos tipos de evento (alta de destinatario y mensaje): asi rabbit los
    // entrega en el orden en que se publicaron. single active consumer: aunque haya varias instancias
    // de notificaciones consume una sola a la vez, y el orden se mantiene.
    // lo que no se puede procesar va al exchange de dead letters y de ahi a la dlq
    @Bean
    public Declarables outboxDeclarables(
            DirectExchange eventosExchange,
            @Value("${donatrack.events.queues.outbox}") String colaOutbox,
            @Value("${donatrack.events.routing-keys.outbox}") String routingKeysOutbox,
            @Value("${donatrack.events.dead-letter.exchange}") String dlxNombre,
            @Value("${donatrack.events.dead-letter.queue}") String dlqNombre
    ) {
        DirectExchange dlx = new DirectExchange(dlxNombre, true, false);
        Queue dlq = QueueBuilder.durable(dlqNombre).build();
        Queue cola = QueueBuilder.durable(colaOutbox)
                .deadLetterExchange(dlxNombre)
                .deadLetterRoutingKey(dlqNombre)
                .singleActiveConsumer()
                .build();

        List<Declarable> declarables = new ArrayList<>(List.of(dlx, dlq, cola,
                BindingBuilder.bind(dlq).to(dlx).with(dlqNombre)));
        // una routing key por servicio que publica (donaciones.notificacion, incentivos.notificacion)
        Arrays.stream(routingKeysOutbox.split(",")).map(String::trim).filter(rk -> !rk.isEmpty())
                .forEach(rk -> declarables.add(BindingBuilder.bind(cola).to(eventosExchange).with(rk)));
        return new Declarables(declarables);
    }

    // fabrica propia para el listener del outbox (los de logistica siguen con la de siempre):
    // un consumidor, reintentos con espera exponencial y al agotarlos rechazo sin reencolar -> dlq
    @Bean
    public SimpleRabbitListenerContainerFactory outboxListenerFactory(
            SimpleRabbitListenerContainerFactoryConfigurer configurer,
            ConnectionFactory connectionFactory,
            @Value("${donatrack.events.reintentos.max:4}") long maxReintentos,
            @Value("${donatrack.events.reintentos.espera-inicial-ms:1000}") long esperaInicialMs,
            @Value("${donatrack.events.reintentos.multiplicador:2.0}") double multiplicador,
            @Value("${donatrack.events.reintentos.espera-maxima-ms:10000}") long esperaMaximaMs
    ) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        configurer.configure(factory, connectionFactory);
        factory.setConcurrentConsumers(1);
        factory.setMaxConcurrentConsumers(1);
        factory.setDefaultRequeueRejected(false);

        RetryPolicy politica = RetryPolicy.builder()
                .maxRetries(maxReintentos)
                .delay(Duration.ofMillis(esperaInicialMs))
                .multiplier(multiplicador)
                .maxDelay(Duration.ofMillis(esperaMaximaMs))
                .predicate(OutboxEventListener::esReintentable)
                .build();
        factory.setAdviceChain(RetryInterceptorBuilder.stateless()
                .retryPolicy(politica)
                .recoverer(aDeadLetter())
                .build());
        return factory;
    }

    private MessageRecoverer aDeadLetter() {
        RejectAndDontRequeueRecoverer rechazar = new RejectAndDontRequeueRecoverer();
        return (mensaje, causa) -> {
            log.error("El evento {} ({}) de {} no se pudo procesar y queda en la dlq: {}",
                    mensaje.getMessageProperties().getMessageId(),
                    mensaje.getMessageProperties().getType(),
                    mensaje.getMessageProperties().getAppId(),
                    causaRaiz(causa).getMessage());
            rechazar.recover(mensaje, causa);
        };
    }

    private static Throwable causaRaiz(Throwable t) {
        Throwable actual = t;
        while (actual.getCause() != null && actual.getCause() != actual)
            actual = actual.getCause();
        return actual;
    }
}
