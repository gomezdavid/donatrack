package ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica;

import java.time.LocalDateTime;
import java.util.List;

// lo que devuelve logistica en GET /camiones/seguimiento para el dashboard de monitoreo
public record SeguimientoCamionResponse(
		CamionResponse camion,
		Posicion posicion,
		Ruta ruta
) {
	public record Posicion(
			Double latitud,
			Double longitud,
			Double velocidad,
			LocalDateTime timestamp
	) {}

	public record Ruta(
			Long id,
			String estado,
			LocalDateTime horarioEstimadoInicio,
			LocalDateTime horarioEstimadoFin,
			Double distanciaTotalKm,
			long paradasVisitadas,
			int paradasTotales,
			Integer proximaParada,
			List<Parada> paradas
	) {
		public int porcentajeAvance() {
			return paradasTotales == 0 ? 0 : (int) Math.round(paradasVisitadas * 100.0 / paradasTotales);
		}
	}

	public record Parada(
			Integer orden,
			Long entregaId,
			String direccion,
			Double latitud,
			Double longitud,
			LocalDateTime horarioEstimadoLlegada,
			String estado
	) {}
}
