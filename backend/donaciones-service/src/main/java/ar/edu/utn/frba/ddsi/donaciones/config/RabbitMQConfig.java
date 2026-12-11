package ar.edu.utn.frba.ddsi.donaciones.config;

import org.springframework.amqp.core.DirectExchange;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// donaciones solo publica: declara el exchange (igual que los demas servicios) para que exista
// aunque arranque primero. la cola y su dlq las declara notificaciones, que es quien consume
@Configuration
public class RabbitMQConfig {

    @Bean
    public DirectExchange eventosExchange(@Value("${donatrack.events.exchange:eventos}") String nombre) {
        return new DirectExchange(nombre, true, false);
    }
}
