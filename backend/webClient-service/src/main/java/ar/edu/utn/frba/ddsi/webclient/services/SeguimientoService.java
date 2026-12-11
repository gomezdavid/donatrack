package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionSeguimientoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.SeguimientoCamionResponse;
import ar.edu.utn.frba.ddsi.webclient.mappers.SeguimientoMapper;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.utils.Paginas;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;

// dashboard de monitoreo de la flota (entrega 3): posicion actual de cada camion y avance
// sobre su ruta, mas las entregas que las entidades marcaron como no recibidas
@Service
@RequiredArgsConstructor
public class SeguimientoService {
	// logistica no deja pedir paginas de mas de 50
	private static final int TAMANIO_PAGINA = 50;

	private final ClientApiCaller caller;

	@Value("${logistica.service.url}")
	private String logisticaUrl;

	public List<CamionSeguimientoDTO> camiones() {
		List<SeguimientoCamionResponse> seguimiento = Paginas.todas(pagina -> caller.get(
				UriComponentsBuilder.fromUriString(logisticaUrl)
						.path("/camiones/seguimiento")
						.queryParam("page", pagina)
						.queryParam("size", TAMANIO_PAGINA)
						.build().toUri(),
				new ParameterizedTypeReference<Pagina<SeguimientoCamionResponse>>() {}));

		return seguimiento.stream()
				.filter(s -> s.camion() != null)
				.map(SeguimientoMapper::toDTO)
				.toList();
	}

	// quedan "no recibidas" hasta que el camion vuelve al deposito y pasan a pendientes
	public List<EntregaResponse> entregasNoRecibidas() {
		return Paginas.todas(pagina -> caller.get(
				UriComponentsBuilder.fromUriString(logisticaUrl)
						.path("/entregas")
						.queryParam("estado", "NO_RECIBIDA")
						.queryParam("page", pagina)
						.queryParam("size", TAMANIO_PAGINA)
						.build().toUri(),
				new ParameterizedTypeReference<Pagina<EntregaResponse>>() {}));
	}
}
