package ar.edu.utn.frba.ddsi.incentivos.config;


import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableRabbit
public class RabbitMQConfig {

    @Value("${donatrack.events.exchange:}")
    private String eventosExchangeName;

    @Value("${donatrack.events.routing-keys.entrega-realizada}")
    private String entregaRealizadaRoutingKey;

    @Value("${donatrack.events.queues.entrega-realizada}")
    private String entregaRealizadaQueueName;

    @Bean
    public DirectExchange eventosExchange() {
        return new DirectExchange(eventosExchangeName, true, false);
    }

    @Bean
    public Queue entregaRealizadaQueue() {
        return QueueBuilder.durable(entregaRealizadaQueueName).build();
    }

    @Bean
    public Binding entregaRealizadaBinding(Queue entregaRealizadaQueue, DirectExchange eventosExchange) {
        return BindingBuilder.bind(entregaRealizadaQueue).to(eventosExchange).with(entregaRealizadaRoutingKey);
    }

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new JacksonJsonMessageConverter();
    }
}
