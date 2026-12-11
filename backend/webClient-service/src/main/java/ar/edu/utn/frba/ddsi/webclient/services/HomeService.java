package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CasaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.home.DonDestacadaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.home.DonEntregadaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.home.EntregaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.NecesidadResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.mappers.HomeMapper;
import ar.edu.utn.frba.ddsi.webclient.mappers.UbicacionMapper;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.utils.Paginas;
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
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class HomeService {
	private final ServerApiCaller caller;

	@Value("${media.service.url}")
	private String mediaUrl;

	@Value("${donaciones.service.url}")
	private String donacionesUrl;

	// el listado de beneficiarios corta en 50 por pagina: se piden por lotes de ids
	private List<BeneficiarioResponse> findBeneficiarios(List<Long> ids) {
		List<BeneficiarioResponse> beneficiarios = new ArrayList<>();
		for (List<Long> lote : Paginas.enLotes(ids, 50)) {
			URI uri = UriComponentsBuilder
					.fromUriString(donacionesUrl)
					.path("/beneficiarios")
					.queryParam("ids", lote)
					.queryParam("size", 50)
					.build().toUri();
			beneficiarios.addAll(caller.get(uri, new ParameterizedTypeReference<Pagina<BeneficiarioResponse>>() {
			}).elementos());
		}
		return beneficiarios;
	}

	// todas las donaciones entregadas, recorriendo las paginas (antes se cortaba en 150)
	private List<SubDonacionResponse> findSubDonsEntregadas() {
		return Paginas.todas(pagina -> caller.get(
				UriComponentsBuilder
						.fromUriString(donacionesUrl)
						.path("/donaciones/subdonaciones")
						.queryParam("estado", "Entregado")
						.queryParam("page", pagina)
						.queryParam("size", 200)
						.build().toUri(),
				new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {}));
	}

	public List<DonDestacadaDTO> findDestacadas(){
		String haceUnMes = LocalDate.now().minusDays(30).toString();

		List<SubDonacionResponse> subDonaciones;


		subDonaciones = buscarDestacadas(haceUnMes, "Entregado");
		if (subDonaciones.isEmpty())
			subDonaciones = buscarDestacadas(haceUnMes, null);

		List<Long> ids = subDonaciones.stream().map(SubDonacionResponse::necesidadId).filter(Objects::nonNull).distinct().toList();

		Map<Long, NecesidadResponse> necesidades = findNecesidadesBySubId(ids);
		return HomeMapper.toResponse(subDonaciones, necesidades);
	}

	public boolean healtCheckMedia(){
		URI uri = UriComponentsBuilder.fromUriString(mediaUrl).path("/health").build().toUri();
		try {
			caller.get(uri, Void.class);
			return true;
		} catch (Exception e) {
			return false;
		}
	}

	private List<SubDonacionResponse> buscarDestacadas(String desde, String estado) {
		UriComponentsBuilder ub = UriComponentsBuilder.fromUriString(donacionesUrl)
				.path("/donaciones/subdonaciones")
				.queryParam("fechaInicio", desde)
				.queryParam("size", 5);
		if (estado != null) ub.queryParam("estado", estado);
		Pagina<SubDonacionResponse> pagina = caller.get(ub.build().toUri(), new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {});
		if (pagina == null || pagina.elementos() == null)
			throw new IllegalStateException("La respuesta de donaciones destacadas está vacía.");
		return pagina.elementos();
	}

	// mapa publico: una marca por entidad que ya recibio donaciones, con el detalle de lo que le
	// llego. sin tope de cantidad (antes 50 entidades y 150 donaciones); el mapa las agrupa
	public List<CasaDTO> agruparEntregasPorBeneficiario() {
		Map<Long, List<SubDonacionResponse>> subDonsPorBen = findSubDonsEntregadas().stream()
				.filter(s -> s.beneficiarioId() != null)
				.collect(Collectors.groupingBy(SubDonacionResponse::beneficiarioId, LinkedHashMap::new, Collectors.toList()));

		if (subDonsPorBen.isEmpty())
			return List.of();

		return findBeneficiarios(new ArrayList<>(subDonsPorBen.keySet()))
				.stream()
				.map(b -> UbicacionMapper.toCasaDTO(
						b,
						subDonsPorBen.getOrDefault(b.id(), List.of()).stream().map(UbicacionMapper::toPedido).toList()
				))
				.toList();
	}

	public List<DonEntregadaDTO> findDonacionesEntregadas(long cantidad) {
		List<SubDonacionResponse> subDonaciones = findSubDonacionesEntregadas(cantidad);

		if (subDonaciones.isEmpty())
			return List.of();

		List<Long> necesidadIds = subDonaciones.stream()
				.map(SubDonacionResponse::necesidadId)
				.filter(Objects::nonNull)
				.distinct()
				.toList();

		Map<Long, NecesidadResponse> necesidades = findNecesidadesBySubId(necesidadIds);

		return subDonaciones.stream()
				.map(sub -> {
					NecesidadResponse necesidad = necesidades.get(sub.necesidadId());
					SubCategoriaResponse subCategoria = sub.subCategoria();

					String beneficiario = (necesidad != null && necesidad.beneficiario() != null)
							? necesidad.beneficiario().razon()
							: null;

					return new DonEntregadaDTO(
							sub.id(),
							subCategoria != null ? subCategoria.descripcion() : null,
							subCategoria != null ? subCategoria.unidad() : null,
							sub.cantidad(),
							beneficiario
					);
				})
				.toList();
	}

	public ResponseEntity<byte[]> getImagen(Long subDonacionId) {
		try {
			URI detalleUri = UriComponentsBuilder.fromUriString(donacionesUrl)
					.path("/donaciones/subdonaciones/{id}")
					.buildAndExpand(subDonacionId)
					.toUri();
			SubDonacionResponse detalle = caller.get(detalleUri, SubDonacionResponse.class);
			if (detalle == null || !"Entregado".equalsIgnoreCase(detalle.estado()))
				return ResponseEntity.notFound().build();
        } catch (ResourceNotFoundException e) {
			return ResponseEntity.notFound().build();
		}

		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
				.path("/imagenes/subdonaciones/{id}")
				.buildAndExpand(subDonacionId)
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


	private Map<Long, NecesidadResponse> findNecesidadesBySubId(List<Long> ids) {
		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
				.path("/necesidades")
				.queryParam("ids", ids)
				.queryParam("size", ids.size())
				.build().toUri();
		Pagina<NecesidadResponse> necesidades = caller.get(uri,new ParameterizedTypeReference<Pagina<NecesidadResponse>>() {});

		return necesidades.elementos().stream().collect(Collectors.toMap(NecesidadResponse::id, n -> n));
	}

	private List<SubDonacionResponse> findSubDonacionesEntregadas(long cantidad){
		String inicioMes = LocalDate.now().withDayOfMonth(1).toString();

		URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
				.path("/donaciones/subdonaciones")
				.queryParam("fechaInicio", inicioMes)
				.queryParam("estado", "Entregado")
				.queryParam("size", cantidad)
				.build().toUri();

		return caller.get(uri, new ParameterizedTypeReference<Pagina<SubDonacionResponse>>(){}).elementos();
	}

}
