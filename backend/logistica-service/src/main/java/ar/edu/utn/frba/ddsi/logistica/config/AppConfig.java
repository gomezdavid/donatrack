package ar.edu.utn.frba.ddsi.logistica.config;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class AppConfig {
    @Bean
    public RestTemplate restTemplate(ObjectProvider<ObservationRegistry> observaciones) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(5000);
        factory.setReadTimeout(15000);
        RestTemplate restTemplate = new RestTemplate(factory);
        // con el registry de spring las llamadas llevan el traceparent: la traza sigue en donaciones
        observaciones.ifAvailable(restTemplate::setObservationRegistry);
        return restTemplate;
    }
}
