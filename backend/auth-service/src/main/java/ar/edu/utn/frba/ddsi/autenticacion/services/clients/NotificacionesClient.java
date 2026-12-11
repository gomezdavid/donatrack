package ar.edu.utn.frba.ddsi.autenticacion.services.clients;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.util.List;

// los mails de donantes y entidades estan en notificaciones, como contactos del destinatario
// (el id del destinatario es el del usuario). auth es el que emite los tokens de servicio,
// asi que se firma el suyo en vez de pedirselo a si mismo
@Component
public class NotificacionesClient {
	private final RestClient restClient;
	private final JwtUtil jwtUtil;

	@Value("${notificaciones.service.url}")
	private String notificacionesUrl;

	@Value("${service.name}")
	private String serviceName;

	public NotificacionesClient(JwtUtil jwtUtil, ObjectProvider<ObservationRegistry> observaciones) {
		this.jwtUtil = jwtUtil;
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(5));
		factory.setReadTimeout(Duration.ofSeconds(10));
		// con el registry de spring la consulta a notificaciones queda en la misma traza
		this.restClient = RestClient.builder().requestFactory(factory)
				.observationRegistry(observaciones.getIfAvailable(() -> ObservationRegistry.NOOP)).build();
	}

	public List<Long> usuariosConMail(String mail) {
		String token = jwtUtil.generarServiceToken(serviceName, List.of(), Rol.SERVICIO);

		// el mail va como variable de la uri para que se codifique entero (un + en el mail
		// sino llega como espacio)
		List<Destinatario> destinatarios = restClient.get()
				.uri(notificacionesUrl + "/destinatarios?mail={mail}", mail)
				.header("Authorization", "Bearer " + token)
				.retrieve()
				.body(new ParameterizedTypeReference<List<Destinatario>>() {});

		return destinatarios == null ? List.of() : destinatarios.stream().map(Destinatario::id).toList();
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record Destinatario(Long id) {}
}
