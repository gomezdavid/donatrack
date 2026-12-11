package ar.edu.utn.frba.ddsi.donaciones.services.clients;



import ar.edu.utn.frba.ddsi.donaciones.dto.gobAr.CalleDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GobArApiCaller {
	private static final int MAX_DIRECCIONES_CACHE = 500;

	// georef es una api externa: sin limite de tiempo, cuando no responde el alta queda colgada
	private final RestTemplate http = crearCliente();

	// direcciones ya resueltas. el importador de csv pide la misma direccion para cada donante
	// y sin esto serian miles de llamadas a la api de georef en una sola importacion
	private final Map<DireccionRequest, DireccionDTO> cache = new ConcurrentHashMap<>();

	public record DireccionesResponse(
			List<CalleDTO> direcciones
	) {}

	private static RestTemplate crearCliente() {
		SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
		factory.setConnectTimeout(Duration.ofSeconds(3));
		factory.setReadTimeout(Duration.ofSeconds(5));
		return new RestTemplate(factory);
	}

	public List<CalleDTO> getCalles(DireccionRequest request) {
		try {
			return buscarCalles(request);
		} catch (GeorefNoDisponibleException e) {
			return List.of();
		}
	}

	// lista vacia si georef respondio y no encontro la direccion.
	// GeorefNoDisponibleException si no se la pudo consultar
	private List<CalleDTO> buscarCalles(DireccionRequest request) {
		String url = "https://apis.datos.gob.ar/georef/api";

		String path = url + "/direcciones?formato=json&campos=nomenclatura,ubicacion";
		path += "&provincia=" + request.provincia();
		path += "&direccion=" + request.calle() + " " + request.altura();

		try {
			DireccionesResponse res = http.getForObject(path, DireccionesResponse.class);
			return res == null || res.direcciones == null ? List.of() : res.direcciones;
		} catch (HttpClientErrorException e) {
			// 4xx: georef rechazo lo que le mandamos (una provincia que no existe, por ejemplo).
			// el 429 es otra cosa: nos esta limitando, la direccion puede estar bien
			if (e.getStatusCode().value() == 429)
				throw new GeorefNoDisponibleException(e);
			return List.of();
		} catch (RestClientException e) {
			// no respondio a tiempo, no hay conexion o devolvio 5xx
			throw new GeorefNoDisponibleException(e);
		}
	}

	// null si la direccion no existe. GeorefNoDisponibleException si georef no se pudo consultar:
	// el que llama decide si sigue sin coordenadas o corta
	public DireccionDTO getCalle(DireccionRequest request) {
		DireccionDTO cacheada = cache.get(request);
		if(cacheada != null)
			return cacheada;

		List<CalleDTO> calles = buscarCalles(request);
		if(calles.isEmpty())
			return null;
		CalleDTO calle = calles.getFirst();
		DireccionDTO direccion = new DireccionDTO(calle.nomenclatura(), calle.ubicacion().lat(), calle.ubicacion().lon());
		if(cache.size() < MAX_DIRECCIONES_CACHE)
			cache.put(request, direccion);
		return direccion;
	}
}
