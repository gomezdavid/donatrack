package ar.edu.utn.frba.ddsi.autenticacion.services.clients;

import ar.edu.utn.frba.ddsi.autenticacion.dto.google.CuentaGoogle;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.UnauthorizedException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.time.Duration;

// login con google (openid connect, flujo authorization code). el cliente web solo manda
// a la persona a google y recibe el codigo; el canje del codigo lo hace este servicio porque
// es el que tiene el secreto. como la respuesta viene directo de google por https, los datos
// de la cuenta se pueden creer sin validar aparte la firma del id token
@Component
public class GoogleClient {
	private static final Logger log = LoggerFactory.getLogger(GoogleClient.class);
	private static final String TOKEN_URL    = "https://oauth2.googleapis.com/token";
	private static final String USERINFO_URL = "https://openidconnect.googleapis.com/v1/userinfo";

	private final RestClient restClient;

	@Value("${google.client-id:}")
	private String clientId;

	@Value("${google.client-secret:}")
	private String clientSecret;

	public GoogleClient() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(5));
		factory.setReadTimeout(Duration.ofSeconds(10));
		this.restClient = RestClient.builder().requestFactory(factory).build();
	}

	public CuentaGoogle cuenta(String code, String redirectUri) {
		if (clientId.isBlank() || clientSecret.isBlank())
			throw new BusinessException("el login con google no esta configurado (faltan GOOGLE_CLIENT_ID y GOOGLE_CLIENT_SECRET)");

		MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
		form.add("grant_type",    "authorization_code");
		form.add("code",          code);
		form.add("redirect_uri",  redirectUri);
		form.add("client_id",     clientId);
		form.add("client_secret", clientSecret);

		try {
			TokenGoogle token = restClient.post().uri(TOKEN_URL)
					.contentType(MediaType.APPLICATION_FORM_URLENCODED)
					.body(form)
					.retrieve()
					.body(TokenGoogle.class);

			return restClient.get().uri(USERINFO_URL)
					.header("Authorization", "Bearer " + token.accessToken())
					.retrieve()
					.body(CuentaGoogle.class);
		} catch (RestClientResponseException e) {
			// codigo vencido o ya usado, o redirect distinta a la registrada en google
			log.warn("google rechazo el codigo: {}", e.getResponseBodyAsString());
			throw new UnauthorizedException("Google no aceptó el inicio de sesión, probá de nuevo");
		} catch (RestClientException e) {
			throw new IllegalStateException("No se pudo hablar con Google: " + e.getMessage());
		}
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	record TokenGoogle(@JsonProperty("access_token") String accessToken) {}
}
