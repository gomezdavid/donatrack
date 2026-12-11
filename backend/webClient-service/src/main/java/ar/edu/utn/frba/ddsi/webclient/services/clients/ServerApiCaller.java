package ar.edu.utn.frba.ddsi.webclient.services.clients;

import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.ErrorResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.ServiceTokenDTO;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.InvalidCredentialsException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.URI;

@Component
public class ServerApiCaller {
	private static final int MAX_IN_MEMORY_SIZE = 16 * 1024 * 1024;
	private final WebClient webClient;

	// con el registry de spring cada llamada lleva el traceparent: la traza del pedido del usuario
	// sigue en el gateway y en el servicio que lo atiende
	public ServerApiCaller(ObjectProvider<ObservationRegistry> observaciones) {
		this.webClient = WebClient.builder()
				.codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(MAX_IN_MEMORY_SIZE))
				.filter(ReenvioDeIp.filtro())
				.observationRegistry(observaciones.getIfAvailable(() -> ObservationRegistry.NOOP))
				.build();
	}

	@Value("${auth.service.url}")
	private String authServiceUrl;
	@Value("${service.secret}")
	private String serviceSecret;
	@Value("${service.name}")
	private String serviceName;

	private String serviceToken;

	private String fetchServiceToken() {
		try {
			ServiceResponse r = webClient
					.post()
					.uri(authServiceUrl + "/auth/service")
					.bodyValue(new ServiceRequest(serviceName, serviceSecret))
					.retrieve()
					.bodyToMono(ServiceResponse.class)
					.block();

			if (r == null || r.accessToken() == null)
				throw new ServerDownException("El servicio de autenticación no devolvió un token");
			return r.accessToken();
		} catch (WebClientResponseException e) {
			ErrorResponse errRes = e.getResponseBodyAs(ErrorResponse.class);
			if(errRes != null)
				throw new ServerDownException(errRes.message());
			throw new ServerDownException("No se pudo obtener el token de servicio: " + e.getMessage());
		} catch (WebClientRequestException e) {
			throw new ServerDownException("No se pudo obtener el token de servicio: " + e.getMessage());
		}
	}

	private boolean isAuthError(WebClientResponseException e) {
		return  e.getStatusCode() == HttpStatus.UNAUTHORIZED ||
				e.getStatusCode() == HttpStatus.FORBIDDEN;
	}

	private RuntimeException translate(WebClientResponseException e) {
		if (e.getStatusCode() == HttpStatus.NOT_FOUND)
			return new ResourceNotFoundException("Recurso no encontrado: " + e.getMessage() + "\n" + "Body: " + e.getResponseBodyAsString());
		if (e.getStatusCode().is5xxServerError())
			return new ServerDownException("Error en el servicio: " + e.getMessage() + "\n" + "Body: " + e.getResponseBodyAsString());
		ErrorResponse errRes = e.getResponseBodyAs(ErrorResponse.class);
		if(errRes != null)
			return new BadRequestException(errRes.message());
		return new BadRequestException(e.getMessage());
	}

	public <T> T executeWithServiceToken(ClientApiCaller.ApiCall<T> apiCall) {
		String token = getServiceToken();
		try {
			return apiCall.execute(token);
		} catch (WebClientResponseException e) {
			if (!isAuthError(e))
				throw translate(e);
			invalidateServiceToken(token);
		} catch (WebClientRequestException e) {
			throw new ServerDownException( e.getMessage());
		} catch (Exception e) {
			throw new ServerDownException("Error inesperado: " + e.getMessage());
		}

		try {
			return apiCall.execute(getServiceToken());
		} catch (WebClientResponseException e) {
			throw translate(e);
		} catch (WebClientRequestException e) {
			throw new ServerDownException("Error de conexión con el servicio: " + e.getMessage());
		} catch (Exception e) {
			throw new ServerDownException("Error inesperado: " + e.getMessage());
		}
	}

	public <T> T get(URI uri, Class<T> responseType) {
		return get(uri, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T post(URI uri, Object object, Class<T> responseType) {
		return post(uri, object, ParameterizedTypeReference.forType(responseType));
	}

	/** Calls public authentication endpoints without obtaining or retrying a service token. */
	public <T> T postWithoutServiceToken(URI uri, Object object, Class<T> responseType) {
		try {
			return webClient.post().uri(uri)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(object)
					.retrieve()
					.bodyToMono(responseType)
					.block();
		} catch (WebClientResponseException e) {
			if (e.getStatusCode() == HttpStatus.BAD_REQUEST
					|| e.getStatusCode() == HttpStatus.UNAUTHORIZED
					|| e.getStatusCode() == HttpStatus.NOT_FOUND)
				throw new InvalidCredentialsException();
			throw translate(e);
		} catch (WebClientRequestException e) {
			throw new ServerDownException("Error de conexión con el servicio de autenticación: " + e.getMessage());
		} catch (Exception e) {
			throw new ServerDownException("Error inesperado en el servicio de autenticación: " + e.getMessage());
		}
	}

	/** Like postWithoutServiceToken, but keeps the service's error message so it can be shown (Google login). */
	public <T> T postWithoutServiceTokenKeepingErrors(URI uri, Object object, Class<T> responseType) {
		try {
			return webClient.post().uri(uri)
					.contentType(MediaType.APPLICATION_JSON)
					.bodyValue(object)
					.retrieve()
					.bodyToMono(responseType)
					.block();
		} catch (WebClientResponseException e) {
			throw translate(e);
		} catch (WebClientRequestException e) {
			throw new ServerDownException("Error de conexión con el servicio de autenticación: " + e.getMessage());
		}
	}

	public <T> T get(URI uri, ParameterizedTypeReference<T> responseType) {
		return executeWithServiceToken(accessToken ->
				webClient.get().uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.retrieve()
						.bodyToMono(responseType)
						.block());
	}

    public <T> T post(URI uri, Object object, ParameterizedTypeReference<T> responseType) {
        return executeWithServiceToken(accessToken ->
                webClient.post().uri(uri)
                        .header("Authorization", "Bearer " + accessToken)
                        .bodyValue(object)
                        .retrieve()
                        .bodyToMono(responseType)
                        .block());
    }

    public <T> T postMultipart(
            URI uri,
            String partName,
            String filename,
            byte[] content,
            MediaType contentType,
            ParameterizedTypeReference<T> responseType
    ) {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part(partName, new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return filename;
            }
        }, contentType);

        return executeWithServiceToken(accessToken ->
                webClient.post().uri(uri)
                        .header("Authorization", "Bearer " + accessToken)
                        .body(BodyInserters.fromMultipartData(builder.build()))
                        .retrieve()
                        .bodyToMono(responseType)
                        .block());
    }

	private synchronized String getServiceToken() {
		if (serviceToken == null)
			serviceToken = fetchServiceToken();
		return serviceToken;
	}

	private synchronized void invalidateServiceToken(String failedToken) {
		if (failedToken.equals(serviceToken))
			serviceToken = null;
	}


	public ResponseEntity<byte[]> getBytes(URI uri) {
		return executeWithServiceToken(accessToken ->
				webClient
						.get()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.retrieve()
						.toEntity(byte[].class)
						.block()
		);
	}

	public <T> T postMultipart(URI uri, MultiValueMap<String, HttpEntity<?>> parts, Class<T> responseType) {
		return executeWithServiceToken(accessToken ->
				webClient
						.post()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.contentType(MediaType.MULTIPART_FORM_DATA)
						.body(BodyInserters.fromMultipartData(parts))
						.retrieve()
						.bodyToMono(responseType)
						.block()
		);
	}
}
