package ar.edu.utn.frba.ddsi.gateway.config;

import io.micrometer.observation.ObservationPredicate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.observation.ClientRequestObservationContext;

@Configuration
public class ObservabilidadConfig {

    // el cliente de eureka usa el mismo RestClient que el gateway: sin esto cada consulta al registry
    // y cada heartbeat (uno cada 10s) quedaria como una traza suelta en tempo
    @Bean
    ObservationPredicate sinTrazasDeEureka() {
        return (nombre, contexto) -> !(contexto instanceof ClientRequestObservationContext cliente
                && cliente.getCarrier() != null
                && cliente.getCarrier().getURI().getPath().startsWith("/eureka/"));
    }
}
