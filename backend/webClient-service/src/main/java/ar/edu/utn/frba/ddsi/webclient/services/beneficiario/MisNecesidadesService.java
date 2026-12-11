package ar.edu.utn.frba.ddsi.webclient.services.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.NecesidadRequestUpdate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.scopes.BuscadorNecesidad;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class MisNecesidadesService {

	private final ClientApiCaller apiCaller;

	@Value("${donaciones.service.url}")
	private String donacionesUrl;

	public Pagina<SubCategoriaResponse> getSubCategorias(PagNomQuery query) {
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/subcategorias")
				.queryParam("page", Math.max(query.pagina(), 1) - 1)
				.queryParam("nombre", query.nombre().isBlank() ? null : query.nombre())
				.queryParam("size", 4)
				.build().toUri();

		return apiCaller.get(uri, new ParameterizedTypeReference<Pagina<SubCategoriaResponse>>(){});
	}

	public SubCategoriaResponse getSubCategoria(Long idSub) {
		if(idSub == null) return null;
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl).path("/subcategorias/" + idSub).build().toUri();
		return apiCaller.get(uri, SubCategoriaResponse.class);
	}

	public Pagina<NecesidadResponse> findNecesidades(Long id, BuscadorNecesidad query) {
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/necesidades")
				.queryParam("beneficiarioId", id)
				.queryParam("subCategoriaId", query.getSubId())
				.queryParam("fechaInicio", query.getFechaInicio())
				.queryParam("estado", query.getEstado())
				.queryParam("descripcion", query.getDescripcion())
				.queryParam("recurrente",
						query.getTipo() == null ? null : query.getTipo().equals("recurrente")
				)
				.build().toUri();
		return apiCaller.get(uri, new ParameterizedTypeReference<Pagina<NecesidadResponse>>(){});
	}

	public List<String> findAllEstadosNecesidad() {
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/necesidades/estados")
				.build().toUri();

		return apiCaller.get(uri, new ParameterizedTypeReference<List<String>>(){});
	}

	public NecesidadResponse findNecesidad(Long benId, Long necId, int pagina) {
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/necesidades/" + necId)
				.queryParam("page", Math.max(pagina - 1, 0))
				.queryParam("size", 3)
				.build().toUri();

		NecesidadResponse nec = apiCaller.get(uri, NecesidadResponse.class);
		if(!Objects.equals(nec.beneficiario().id(), benId))
			throw new ResourceNotFoundException("Necesidad no se encontró");
		return nec;
	}

	public void finalizarRepeticion(Long benId, NecesidadResponse necesidad) {
		findNecesidad(benId, necesidad.id(), 0);

		NecesidadRequestUpdate req = new NecesidadRequestUpdate(
				benId, necesidad.descripcion(), null
		);

		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/necesidades/" + necesidad.id())
				.build().toUri();

		apiCaller.put(uri, req, NecesidadResponse.class);
	}
}
