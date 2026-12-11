package ar.edu.utn.frba.ddsi.commons.auth.clients;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import java.time.Duration;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceResponse;

import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.util.Objects;

@Component
public class PrivateServerApiCaller {
	// con timeouts: si el otro servicio se cuelga no queremos que nos deje los hilos trabados
	private final RestTemplate http = conTimeouts();

	private static RestTemplate conTimeouts() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(5));
		factory.setReadTimeout(Duration.ofSeconds(20));
		return new RestTemplate(factory);
	}

	// con el registry de spring cada llamada lleva el traceparent y la traza sigue en el otro servicio.
	// es por setter porque los servicios lo crean con new en su SecurityConfig
	@Autowired(required = false)
	public void setObservationRegistry(ObservationRegistry observationRegistry) {
		http.setObservationRegistry(observationRegistry);
	}

	@Value("${auth.service.url:http://localhost:8085}")
	private String baseUrl;
	@Value("${service.secret}")
	private String serviceSecret;
	@Value("${service.name}")
	private String serviceNombre;

	private String serviceToken;

	private String fetchServiceToken() {
		try {
			ServiceResponse response = http.postForEntity(
					baseUrl + "/auth/service",
					new ServiceRequest(serviceNombre, serviceSecret),
					ServiceResponse.class
			).getBody();

			if (response == null || response.accessToken() == null) {
				throw new BadRequestException(
						"El servicio de autenticación no devolvió un token"
				);
			}
			return response.accessToken();
		} catch (ResourceAccessException e) {
			throw new BadRequestException("No se pudo conectar con el servicio de autenticación: " + e.getMessage());
		} catch (HttpStatusCodeException e) {
			throw translate(e);
		}
	}

	private boolean isAuthError(HttpStatusCodeException e) {
		return e.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value()
				|| e.getStatusCode().value() == HttpStatus.FORBIDDEN.value();
	}

	private RuntimeException translate(HttpStatusCodeException e) {
		String message = e.getMessage() + "\nBody: " + e.getResponseBodyAsString();

		if (e.getStatusCode().value() == HttpStatus.NOT_FOUND.value())
			return new ResourceNotFoundException("Recurso no encontrado: " + message);

		if (e.getStatusCode().is5xxServerError())
			return new BadRequestException("Error en el servicio: " + message);

		return new BadRequestException("Error HTTP " + e.getStatusCode().value() + ": " + message);
	}

	private HttpHeaders headers(String accessToken) {
		HttpHeaders headers = new HttpHeaders();
		headers.setBearerAuth(accessToken);
		headers.setAccept(java.util.List.of(MediaType.APPLICATION_JSON));
		return headers;
	}

	private <T> T executeOnce(ApiCall<T> apiCall, String token) {
		try {
			return apiCall.execute(token);
		} catch (HttpStatusCodeException e) {
			throw translate(e);
		} catch (ResourceAccessException e) {
			throw new BadRequestException("Error de conexión con el servicio: " + e.getMessage());
		} catch (Exception e) {
			throw new BadRequestException("Error inesperado: " + e.getMessage());
		}
	}

	public <T> T executeWithServiceToken(ApiCall<T> apiCall) {
		String token = getServiceToken();
		try {
			return apiCall.execute(token);
		} catch (HttpStatusCodeException e) {
			if (!isAuthError(e)) throw translate(e);
			invalidateServiceToken(token);
		} catch (ResourceAccessException e) {
			throw new BadRequestException("Error de conexión con el servicio: " + e.getMessage());
		} catch (Exception e) {
			throw new BadRequestException("Error inesperado: " + e.getMessage());
		}

		String freshToken = getServiceToken();
		return executeOnce(apiCall, freshToken);
	}

	public <T> T get(URI uri, Class<T> responseType) {
		return get(uri, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T get(URI uri, ParameterizedTypeReference<T> responseType) {
		return executeWithServiceToken(accessToken -> {
			HttpEntity<Void> entity = new HttpEntity<>(headers(accessToken));
			ResponseEntity<T> response = http.exchange(uri, HttpMethod.GET, entity, responseType);
			return response.getBody();
		});
	}

	public <T> T post(URI uri, Object body, Class<T> responseType) {
		return post(uri, body, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T post(URI uri, Object body, ParameterizedTypeReference<T> responseType) {
		return executeWithServiceToken(accessToken -> {
			HttpHeaders headers = headers(accessToken);
			headers.setContentType(MediaType.APPLICATION_JSON);
			HttpEntity<Object> entity = new HttpEntity<>(body, headers);
			ResponseEntity<T> response = http.exchange(uri, HttpMethod.POST, entity, responseType);
			return response.getBody();
		});
	}

	private synchronized String getServiceToken() {
		if (serviceToken == null) serviceToken = fetchServiceToken();
		return serviceToken;
	}

	private synchronized void invalidateServiceToken(String failedToken) {
		if (Objects.equals(failedToken, serviceToken)) serviceToken = null;
	}

	@FunctionalInterface
	public interface ApiCall<T> {
		T execute(String accessToken) throws Exception;
	}
}