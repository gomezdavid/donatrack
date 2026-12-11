package ar.edu.utn.frba.ddsi.webclient.services.clients;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.RefreshTokenDTO;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import jakarta.servlet.http.HttpServletRequest;
import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.util.MultiValueMap;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

import java.net.URI;
import java.util.Objects;

@Component
public class ClientApiCaller {
	// el default de WebClient es 256KB y la vista previa de un csv de 20k filas son ~4MB de json
	private static final int MAX_IN_MEMORY_SIZE = 16 * 1024 * 1024;
	private final WebClient webClient;
	private final String authServiceUrl;

	public ClientApiCaller(
			@Value("${auth.service.url}") String authServiceUrl,
			ObjectProvider<ObservationRegistry> observaciones
	) {
		// con el registry de spring cada llamada lleva el traceparent (la traza sigue en los backends)
		this.webClient = WebClient.builder()
				.codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(MAX_IN_MEMORY_SIZE))
				.filter(ReenvioDeIp.filtro())
				.observationRegistry(observaciones.getIfAvailable(() -> ObservationRegistry.NOOP))
				.build();
		this.authServiceUrl = authServiceUrl;
	}

	public <T> T executeWithTokenRetry(ApiCall<T> apiCall) {
		String accessToken = getAccessTokenFromSession();
		String refreshToken = getRefreshTokenFromSession();

		if (accessToken == null)
			throw new RuntimeException("No hay token de acceso disponible");

		try {
			return apiCall.execute(accessToken);
		} catch (WebClientResponseException e) {
			boolean noAutorizado = e.getStatusCode() == HttpStatus.UNAUTHORIZED || e.getStatusCode() == HttpStatus.FORBIDDEN;
			if (!noAutorizado || refreshToken == null) throw traducir(e);

			try {
				AuthResponseDTO newTokens = refreshToken(refreshToken);
				return apiCall.execute(newTokens.accessToken());
			} catch (WebClientResponseException retryError) {
				throw traducir(retryError);
			} catch (WebClientRequestException retryError) {
				throw new ServerDownException("Error de conexión al refrescar o reintentar: " + retryError.getMessage());
			} catch (Exception ex) {
				throw new RuntimeException("oucrrió un error inesperado: " + ex.getMessage());
			}
		} catch (WebClientRequestException e) {
			throw new ServerDownException("Error de conexión con el servicio: " + e.getMessage());
		} catch (Exception e) {
			throw new RuntimeException("oucrrió un error inesperado: " + e.getMessage());
		}
	}

	private RuntimeException traducir(WebClientResponseException e) {
		String detalle = e.getMessage() + "\nBody: " + e.getResponseBodyAsString();
		int status = e.getStatusCode().value();

		if (status == 404) return new ResourceNotFoundException("Recurso no encontrado: " + detalle);
		if (status == 400) return new BadRequestException("Error en la request: " + detalle);
		if (status == 502 || status == 503 || status == 504)
			return new ServerDownException("Servicio no disponible: " + detalle);
		return new RuntimeException("Error en llamada al API: " + detalle, e);
	}

	public <T> T get(URI uri, Class<T> responseType) {
		return get(uri, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T post(URI uri, Object body, Class<T> responseType) {
		return post(uri, body, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T post(URI uri, Class<T> responseType) {
		return post(uri, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T put(URI uri, Object body, Class<T> responseType) {
		return put(uri, body, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T put(URI uri, Class<T> responseType) {
		return put(uri, ParameterizedTypeReference.forType(responseType));
	}

	public <T> T get(URI uri, ParameterizedTypeReference<T> responseType) {
		return executeWithTokenRetry(accessToken ->
				webClient
						.get()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.retrieve()
						.bodyToMono(responseType)
						.block()
		);
	}

	public <T> T post(URI uri, Object body, ParameterizedTypeReference<T> responseType) {
		return executeWithTokenRetry(accessToken ->
				webClient
						.post()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.bodyValue(body)
						.retrieve()
						.bodyToMono(responseType)
						.block()
		);
	}

	public <T> T post(URI uri, ParameterizedTypeReference<T> responseType) {
		return executeWithTokenRetry(accessToken ->
				webClient
						.post()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.retrieve()
						.bodyToMono(responseType)
						.block()
		);
	}

	public <T> T put(URI uri, Object body, ParameterizedTypeReference<T> responseType) {
		return executeWithTokenRetry(accessToken ->
				webClient
						.put()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.bodyValue(body)
						.retrieve()
						.bodyToMono(responseType)
						.block()
		);
	}

	public <T> T put(URI uri, ParameterizedTypeReference<T> responseType) {
		return executeWithTokenRetry(accessToken ->
				webClient
						.put()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.retrieve()
						.bodyToMono(responseType)
						.block()
		);
	}

	public void delete(URI uri) {
		executeWithTokenRetry(accessToken -> {
			webClient
					.delete()
					.uri(uri)
					.header("Authorization", "Bearer " + accessToken)
					.retrieve()
					.bodyToMono(Void.class)
					.block();
			return null;
		});
	}

	private AuthResponseDTO refreshToken(String refreshToken) {
		try {
			RefreshTokenDTO refreshRequest = new RefreshTokenDTO(refreshToken);

			AuthResponseDTO response = webClient
					.post()
					.uri(authServiceUrl + "/auth/refresh")
					.bodyValue(refreshRequest)
					.retrieve()
					.bodyToMono(AuthResponseDTO.class)
					.block();

			assert response != null;
			updateTokensInSession(response.accessToken(), response.refreshToken());
			return response;
		} catch (Exception e) {
			throw new RuntimeException("Error al refrescar token: " + e.getMessage(), e);
		}
	}

	private String getAccessTokenFromSession() {
		ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
		HttpServletRequest request = attributes.getRequest();
		return (String) request.getSession().getAttribute("accessToken");
	}

	private String getRefreshTokenFromSession() {
		ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
		HttpServletRequest request = attributes.getRequest();
		return (String) request.getSession().getAttribute("refreshToken");
	}

	private void updateTokensInSession(String accessToken, String refreshToken) {
		ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.currentRequestAttributes();
		HttpServletRequest request = attributes.getRequest();

		request.getSession().setAttribute("accessToken", accessToken);
		request.getSession().setAttribute("refreshToken", refreshToken);
	}


	@FunctionalInterface
	public interface ApiCall<T> {
		T execute(String accessToken) throws Exception;
	}






	public ResponseEntity<byte[]> getBytes(URI uri) {
		return executeWithTokenRetry(accessToken ->
				webClient
						.get()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.retrieve()
						.toEntity(byte[].class)
						.block()
		);
	}


	public <T> T postImg(URI uri, MultipartFile img, Class<T> responseType) {
		MultipartBodyBuilder builder = new MultipartBodyBuilder();
		builder.part("file", img.getResource())
				.filename(Objects.requireNonNull(img.getOriginalFilename()))
				.contentType(MediaType.parseMediaType(Objects.requireNonNull(img.getContentType())));

		return postMultipart(uri, builder.build(), responseType);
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

		return executeWithTokenRetry(accessToken ->
				webClient
						.post()
						.uri(uri)
						.header("Authorization", "Bearer " + accessToken)
						.body(BodyInserters.fromMultipartData(builder.build()))
						.retrieve()
						.bodyToMono(responseType)
						.block()
		);
	}

	public <T> T postMultipart(URI uri, MultiValueMap<String, HttpEntity<?>> parts, Class<T> responseType) {
		return executeWithTokenRetry(accessToken ->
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
