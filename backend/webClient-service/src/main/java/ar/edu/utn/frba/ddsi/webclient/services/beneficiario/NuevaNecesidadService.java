package ar.edu.utn.frba.ddsi.webclient.services.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.PedidoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.CategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.NecesidadRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.PedidoRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.scopes.BorradorNecesidad;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class NuevaNecesidadService {
	private final ClientApiCaller apiCaller;

	@Value("${donaciones.service.url}")
	private String donacionesUrl;

	public Pagina<SubCategoriaResponse> getSubCategorias(BorradorNecesidad borrador) {
		PagNomQuery query = borrador.getPedQuery();
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/subcategorias")
				.queryParam("page", Math.max(query.pagina() - 1, 0))
				.queryParam("size", 4)
				.queryParam("catId", borrador.getCatId())
				.queryParam("nombre", query.nombre())
				.build().toUri();

		return apiCaller.get(uri, new ParameterizedTypeReference<Pagina<SubCategoriaResponse>>(){});
	}

	public Pagina<CategoriaResponse> getCategorias(BorradorNecesidad borrador) {
		PagNomQuery query = borrador.getCatQuery();
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/categorias")
				.queryParam("page", Math.max(query.pagina() - 1, 0))
				.queryParam("size", 4)
				.queryParam("nombre", query.nombre())
				.build().toUri();
		return apiCaller.get(uri, new ParameterizedTypeReference<Pagina<CategoriaResponse>>(){});
	}

	public CategoriaResponse getCategoria(BorradorNecesidad borrador) {
		if(borrador.getCatId() == null) return null;
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl).path("/categorias/" + borrador.getCatId()).build().toUri();
		return apiCaller.get(uri, CategoriaResponse.class);
	}

	public SubCategoriaResponse getSubcategoria(BorradorNecesidad borrador) {
		if (borrador.getPedId() == null) return null;
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl).path("/subcategorias/" + borrador.getPedId()).build().toUri();
		SubCategoriaResponse sub = apiCaller.get(uri, SubCategoriaResponse.class);
		if(borrador.getCatId() != null && !Objects.equals(sub.categoriaId(), borrador.getCatId()))
			return null;
		return sub;
	}

	public Long registrar(Long benId, BorradorNecesidad d, List<PedidoDTO> lista) {
		NecesidadRequestCreate pedido = new NecesidadRequestCreate(
				benId,
				d.getDescripcion(),
				Objects.equals(d.getTipo(), "recurrente") ? LocalDate.now().plusDays(d.getCantidadDias()) : null,
				lista
						.stream()
						.map(p -> new PedidoRequestCreate(p.id(), p.objetivo()))
						.toList()
		);
		URI uri = UriComponentsBuilder
				.fromUriString(donacionesUrl)
				.path("/necesidades")
				.build()
				.toUri();

		return apiCaller.post(uri, pedido, NecesidadResponse.class).id();
	}
}
