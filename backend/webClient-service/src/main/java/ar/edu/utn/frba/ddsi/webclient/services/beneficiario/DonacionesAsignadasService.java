package ar.edu.utn.frba.ddsi.webclient.services.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.scopes.BuscadorDonacion;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class DonacionesAsignadasService {

	public final Map<String, String> ESTADOS = Map.of(
			"Asignado", "pendiente",
			"EnTraslado", "en translado",
			"EntregaFallida", "entrega fallida",
			"Entregado", "entregado"
	);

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
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl).path("/subcategorias/" + idSub).build().toUri();
		return apiCaller.get(uri, SubCategoriaResponse.class);
	}

	public Pagina<SubDonacionResponse> findDonaciones(Long id, BuscadorDonacion buscador) {
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/donaciones/subdonaciones")
				.queryParam("beneficiarioId", id)
				.queryParam("subCategoriaId", buscador.getSubId())
				.queryParam("necesidadId", buscador.getNecId())
				.queryParam("estado", buscador.getEstado())
				.queryParam("donanteNombre", buscador.getDonante())
				.build().toUri();

		return  apiCaller.get(uri, new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {});
	}

	public ResponseEntity<byte[]> getImagenSubdonacion(Long id){
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
				.path("/imagenes/subdonaciones/{id}")
				.buildAndExpand(id)
				.toUri();
		return apiCaller.getBytes(uri);
	}
}
