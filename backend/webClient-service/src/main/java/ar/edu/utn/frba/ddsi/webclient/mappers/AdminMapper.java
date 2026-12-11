package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin.*;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.CoincidenciaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.PuntajeResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;

import java.util.List;
import java.util.Map;
import java.util.Objects;

public class AdminMapper {
	public static final Map<String, String> ALGORITMO_LABELS = Map.of(
			"COMPATIBILIDAD_SEMANTICA", "Compatibilidad semantica",
			"PRIORIDAD_SUBATENDIDOS", "Prioridad a subatendidos"
	);

	public static final String ALGORITMO_TODOS = "TODOS";

	public static String etiquetaAlgoritmo(String algoritmo) {
		return ALGORITMO_LABELS.getOrDefault(algoritmo, algoritmo.replace('_', ' '));
	}

	public static AlgoritmoOpcionDTO toAlgoritmoOpcion(String alg){
		return new AlgoritmoOpcionDTO(alg, etiquetaAlgoritmo(alg));
	}

	public static CamionDTO toCamionDTO(CamionResponse camion) {
		return new CamionDTO(
				camion.usuarioId(),
				camion.patente(),
				camion.altura(),
				camion.capacidadDeVolumen(),
				camion.capacidadDeCarga(),
				camion.estadoCamion()
		);
	}

	public static AsignacionAlternativaDTO toAlternativa(PuntajeResponse puntaje) {
		return new AsignacionAlternativaDTO(
				puntaje.pedidoId(),
				puntaje.beneficiarioNombre(),
				puntaje.necesidadDescripcion(),
				puntaje.puntaje()
		);
	}


	public static AsignacionViewDTO toAsignacionView(RankingResponse ranking, String algoritmo) {
		List<PuntajeResponse> interseccion = ranking.coincidencias() != null ? ranking.coincidencias() : List.of();
		List<CoincidenciaResponse> porAlgoritmo = (ranking.asignacionesAlgoritmos() != null
				&& ranking.asignacionesAlgoritmos().elementos() != null)
				? ranking.asignacionesAlgoritmos().elementos()
				: List.of();

		List<PuntajeResponse> seleccion = interseccion;
		if (algoritmo != null && !ALGORITMO_TODOS.equals(algoritmo)) {
			seleccion = porAlgoritmo.stream()
					.filter(c -> algoritmo.equals(c.algoritmo()))
					.map(CoincidenciaResponse::necesidades)
					.filter(Objects::nonNull)
					.findFirst()
					.orElse(List.of());
		}

		PuntajeResponse recomendado = seleccion.isEmpty() ? null : seleccion.getFirst();
		List<AsignacionAlternativaDTO> alternativas = seleccion.stream()
				.skip(1)
				.map(AdminMapper::toAlternativa)
				.toList();

		List<RankingPorAlgoritmoDTO> rankingsPorAlgoritmo = porAlgoritmo.stream()
				.map(c -> new RankingPorAlgoritmoDTO(
						AdminMapper.etiquetaAlgoritmo(c.algoritmo()),
						c.necesidades() != null
								? c.necesidades().stream().map(AdminMapper::toAlternativa).toList()
								: List.of()))
				.toList();

		return new AsignacionViewDTO(
				ranking.subdonacionId(),
				ranking.donanteNombre(),
				ranking.subCategoria(),
				ranking.unidad(),
				ranking.cantidad(),
				recomendado != null ? recomendado.pedidoId() : null,
				recomendado != null ? recomendado.beneficiarioNombre() : null,
				recomendado != null ? recomendado.necesidadDescripcion() : null,
				recomendado != null ? recomendado.puntaje() : 0.0,
				alternativas,
				rankingsPorAlgoritmo
		);
	}

}


