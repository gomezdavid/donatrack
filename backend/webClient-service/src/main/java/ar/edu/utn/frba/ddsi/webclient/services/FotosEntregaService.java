package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.Duration;
import java.util.List;

// fotos que subio la entidad al recibir una donacion. son publicas (la galeria se ve sin login),
// asi que se piden con el token del cliente web y las usan la galeria, el mapa y los paneles
@Service
@RequiredArgsConstructor
public class FotosEntregaService {
	private final ServerApiCaller caller;

	@Value("${donaciones.service.url}")
	private String donacionesUrl;

	public int cantidad(Long subDonacionId) {
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
				.path("/imagenes/subdonaciones/{id}/fotos")
				.buildAndExpand(subDonacionId)
				.toUri();
		try {
			List<String> fotos = caller.get(uri, new ParameterizedTypeReference<List<String>>() {});
			return fotos == null ? 0 : fotos.size();
		} catch (ResourceNotFoundException e) {
			return 0;
		}
	}

	public ResponseEntity<byte[]> foto(Long subDonacionId, int indice) {
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
				.path("/imagenes/subdonaciones/{id}/fotos/{indice}")
				.buildAndExpand(subDonacionId, indice)
				.toUri();
		try {
			ResponseEntity<byte[]> respuesta = caller.getBytes(uri);
			if (respuesta.getBody() == null || respuesta.getBody().length == 0)
				return ResponseEntity.notFound().build();

			ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
					.cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePublic());
			MediaType tipo = respuesta.getHeaders().getContentType();
			if (tipo != null)
				builder.contentType(tipo);
			return builder.body(respuesta.getBody());
		} catch (ResourceNotFoundException e) {
			return ResponseEntity.notFound().build();
		}
	}
}
