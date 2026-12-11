package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionSeguimientoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.SeguimientoCamionResponse;

import java.util.List;
import java.util.Map;

public class SeguimientoMapper {

	private static final Map<String, String> ESTADOS_CAMION = Map.of(
			"DISPONIBLE",        "Disponible",
			"OCUPADO",           "En ruta",
			"FUERA_DE_SERVICIO", "Fuera de servicio"
	);

	private static final Map<String, String> ESTADOS_RUTA = Map.of(
			"PLANIFICA",  "Planificada",
			"EN_CURSO",   "En curso",
			"COMPLETADA", "Completada"
	);

	private static final Map<String, String> ESTADOS_ENTREGA = Map.of(
			"ASIGNADA",    "Asignada",
			"EN_TRASLADO", "En traslado",
			"ENTREGADA",   "Entregada",
			"NO_RECIBIDA", "No recibida",
			"PENDIENTE",   "Pendiente"
	);

	public static CamionSeguimientoDTO toDTO(SeguimientoCamionResponse res) {
		SeguimientoCamionResponse.Posicion pos = res.posicion();
		return new CamionSeguimientoDTO(
				res.camion().id(),
				res.camion().patente(),
				etiqueta(ESTADOS_CAMION, res.camion().estadoCamion()),
				pos != null ? pos.latitud() : null,
				pos != null ? pos.longitud() : null,
				pos != null ? pos.velocidad() : null,
				pos != null ? pos.timestamp() : null,
				toRutaDTO(res.ruta())
		);
	}

	private static CamionSeguimientoDTO.RutaDTO toRutaDTO(SeguimientoCamionResponse.Ruta ruta) {
		if (ruta == null)
			return null;

		List<CamionSeguimientoDTO.ParadaDTO> paradas = ruta.paradas() == null ? List.of() : ruta.paradas().stream()
				.map(p -> new CamionSeguimientoDTO.ParadaDTO(
						p.orden(),
						p.entregaId(),
						p.direccion(),
						p.latitud(),
						p.longitud(),
						p.horarioEstimadoLlegada(),
						etiqueta(ESTADOS_ENTREGA, p.estado())
				))
				.toList();

		return new CamionSeguimientoDTO.RutaDTO(
				ruta.id(),
				etiqueta(ESTADOS_RUTA, ruta.estado()),
				ruta.paradasVisitadas(),
				ruta.paradasTotales(),
				ruta.porcentajeAvance(),
				ruta.proximaParada(),
				ruta.horarioEstimadoInicio(),
				ruta.horarioEstimadoFin(),
				ruta.distanciaTotalKm(),
				paradas
		);
	}

	private static String etiqueta(Map<String, String> etiquetas, String estado) {
		if (estado == null)
			return "Sin datos";
		return etiquetas.getOrDefault(estado, estado);
	}
}
