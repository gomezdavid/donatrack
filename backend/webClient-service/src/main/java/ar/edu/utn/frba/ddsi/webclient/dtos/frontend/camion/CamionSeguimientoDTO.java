package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion;

import java.time.LocalDateTime;
import java.util.List;

// una fila del dashboard de seguimiento: lo usa la tabla (ssr) y el json que refresca el mapa
public record CamionSeguimientoDTO(
		Long id,
		String patente,
		String estado,
		Double latitud,
		Double longitud,
		Double velocidad,
		LocalDateTime ultimaActualizacion,
		RutaDTO ruta
) {
	public record RutaDTO(
			Long id,
			String estado,
			long paradasVisitadas,
			int paradasTotales,
			int avance,
			Integer proximaParada,
			LocalDateTime inicioEstimado,
			LocalDateTime finEstimado,
			Double distanciaKm,
			List<ParadaDTO> paradas
	) {}

	public record ParadaDTO(
			Integer orden,
			Long entregaId,
			String direccion,
			Double latitud,
			Double longitud,
			LocalDateTime llegadaEstimada,
			String estado
	) {}
}
