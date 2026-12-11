package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CasaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.PedidoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.UbicacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.UbicacionResponse;
import ar.edu.utn.frba.ddsi.webclient.mappers.UbicacionMapper;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import ar.edu.utn.frba.ddsi.webclient.utils.Paginas;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

// mapa de seguimiento de la entidad y del donante: sus entregas en traslado, agrupadas por el
// camion que las lleva, con la ultima posicion de cada camion
@Service
@RequiredArgsConstructor
public class UbicacionesService {
	// logistica y el listado de beneficiarios no devuelven mas de 50 por pagina
	private static final int TAMANIO_PAGINA = 50;

	private final ClientApiCaller clientApiCaller;
	private final ServerApiCaller serverApiCaller;

	@Value("${donaciones.service.url}")
	private String donacionesUrl;

	@Value("${logistica.service.url}")
	private String logisticaUrl;

	private List<SubDonacionResponse> getSubDonaciones(String filtro, Long id, List<Long> ids) {
		List<SubDonacionResponse> subDonaciones = new ArrayList<>();
		for (List<Long> lote : Paginas.enLotes(ids, TAMANIO_PAGINA)) {
			URI uri = UriComponentsBuilder
					.fromUriString(donacionesUrl)
					.path("/donaciones/subdonaciones")
					.queryParam("ids", lote)
					.queryParam(filtro, id)
					.queryParam("size", lote.size())
					.build().toUri();
			subDonaciones.addAll(clientApiCaller.get(uri, new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {}).elementos());
		}
		return subDonaciones;
	}

	private List<EntregaResponse> getEntregasEnTraslado(String filtro, Long id) {
		return Paginas.todas(pagina -> clientApiCaller.get(
				UriComponentsBuilder
						.fromUriString(logisticaUrl)
						.path("/entregas")
						.queryParam(filtro, id)
						.queryParam("estado", "EN_TRASLADO")
						.queryParam("page", pagina)
						.queryParam("size", TAMANIO_PAGINA)
						.build().toUri(),
				new ParameterizedTypeReference<Pagina<EntregaResponse>>() {}));
	}

	private List<UbicacionResponse> getUbicaciones(List<Long> ids) {
		return Paginas.todas(pagina -> clientApiCaller.get(
				UriComponentsBuilder
						.fromUriString(logisticaUrl)
						.path("/logistica-service/ubicacion")
						.queryParam("camionIds", ids)
						.queryParam("page", pagina)
						.queryParam("size", TAMANIO_PAGINA)
						.build().toUri(),
				new ParameterizedTypeReference<Pagina<UbicacionResponse>>() {}));
	}

	private List<BeneficiarioResponse> findBeneficiarios(List<Long> ids) {
		List<BeneficiarioResponse> beneficiarios = new ArrayList<>();
		for (List<Long> lote : Paginas.enLotes(ids, TAMANIO_PAGINA)) {
			URI uri = UriComponentsBuilder.fromUriString(donacionesUrl)
					.path("/beneficiarios")
					.queryParam("ids", lote)
					.queryParam("size", TAMANIO_PAGINA)
					.build().toUri();
			beneficiarios.addAll(serverApiCaller.get(uri, new ParameterizedTypeReference<Pagina<BeneficiarioResponse>>() {}).elementos());
		}
		return beneficiarios;
	}

	public List<CamionDTO> getPedidos(BeneficiarioResponse beneficiario) {
		return armarCamiones("beneficiarioId", beneficiario.id());
	}

	public List<CamionDTO> getPedidos(DonanteResponse donante) {
		return armarCamiones("donanteId", donante.id());
	}

	private List<CamionDTO> armarCamiones(String filtro, Long id) {
		List<EntregaResponse> entregas = getEntregasEnTraslado(filtro, id).stream()
				.filter(e -> e.camionResponsable() != null)
				.toList();

		if (entregas.isEmpty())
			return List.of();

		List<Long> entregaIds = entregas.stream().map(EntregaResponse::id).toList();

		// la entrega de logistica y la subdonacion comparten el id
		Map<Long, SubDonacionResponse> subdonacionPorId = getSubDonaciones(filtro, id, entregaIds).stream()
				.collect(Collectors.toMap(SubDonacionResponse::id, Function.identity(), (a, b) -> a));

		Map<Long, CamionResponse> camionPorId = new LinkedHashMap<>();
		Map<Long, List<SubDonacionResponse>> subDonacionesPorCamion = new LinkedHashMap<>();
		entregas.forEach(e -> {
			camionPorId.putIfAbsent(e.camionId(), e.camionResponsable());
			SubDonacionResponse sub = subdonacionPorId.get(e.id());
			if (sub != null)
				subDonacionesPorCamion.computeIfAbsent(e.camionId(), k -> new ArrayList<>()).add(sub);
		});

		Map<Long, UbicacionResponse> ubicacionPorCamion = getUbicaciones(new ArrayList<>(camionPorId.keySet()))
				.stream()
				.collect(Collectors.toMap(UbicacionResponse::camionId, Function.identity(), (a, b) -> a));

		return camionPorId.values().stream()
				.map(camion -> UbicacionMapper.toCamionDTO(
						subDonacionesPorCamion.getOrDefault(camion.id(), List.of()),
						camion,
						ubicacionPorCamion.get(camion.id())
				))
				.toList();
	}

	public List<CasaDTO> getBeneficiarios(List<CamionDTO> camiones){
		Map<Long, List<PedidoDTO>> pedidoPorBenId = camiones
				.stream()
				.map(CamionDTO::pedidos)
				.flatMap(List::stream)
				.filter(p -> p.beneficiarioId() != null)
				.collect(
						Collectors.groupingBy(
								PedidoDTO::beneficiarioId,
								LinkedHashMap::new,
								Collectors.toList()
						)
				);
		if (pedidoPorBenId.isEmpty())
			return List.of();

		return findBeneficiarios(new ArrayList<>(pedidoPorBenId.keySet())).stream()
				.map(b -> UbicacionMapper.toCasaDTO(b, pedidoPorBenId.getOrDefault(b.id(), List.of())))
				.toList();
	}

	public List<UbicacionDTO> updateUbicaciones(List<Long> ids) {
		return getUbicaciones(ids).stream().map(UbicacionMapper::toUbicacionDTO).toList();
	}
}
