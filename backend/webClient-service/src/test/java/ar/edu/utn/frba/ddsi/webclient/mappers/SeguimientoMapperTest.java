package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionSeguimientoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.SeguimientoCamionResponse;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SeguimientoMapperTest {

	private static final CamionResponse CAMION = new CamionResponse(1L, 10L, "AB123CD", 2.5, 10.0, 1000.0, "OCUPADO");

	@Test
	void armaLaFilaConPosicionAvanceYEtiquetas() {
		LocalDateTime ahora = LocalDateTime.of(2026, 12, 9, 10, 30);
		SeguimientoCamionResponse.Ruta ruta = new SeguimientoCamionResponse.Ruta(
				4L, "EN_CURSO", ahora.minusHours(1), ahora.plusHours(2), 12.5,
				1, 3, 2,
				List.of(
						new SeguimientoCamionResponse.Parada(1, 7L, "Calle 1", -34.6, -58.4, ahora, "ENTREGADA"),
						new SeguimientoCamionResponse.Parada(2, 8L, "Calle 2", -34.61, -58.41, ahora.plusMinutes(20), "EN_TRASLADO"),
						new SeguimientoCamionResponse.Parada(3, 9L, "Calle 3", -34.62, -58.42, ahora.plusMinutes(40), "NO_RECIBIDA")
				));

		CamionSeguimientoDTO dto = SeguimientoMapper.toDTO(new SeguimientoCamionResponse(
				CAMION, new SeguimientoCamionResponse.Posicion(-34.605, -58.405, 42.0, ahora), ruta));

		assertEquals("AB123CD", dto.patente());
		assertEquals("En ruta", dto.estado());
		assertEquals(42.0, dto.velocidad());
		assertEquals(ahora, dto.ultimaActualizacion());
		assertEquals("En curso", dto.ruta().estado());
		assertEquals(33, dto.ruta().avance());
		assertEquals(2, dto.ruta().proximaParada());
		assertEquals(List.of("Entregada", "En traslado", "No recibida"),
				dto.ruta().paradas().stream().map(CamionSeguimientoDTO.ParadaDTO::estado).toList());
	}

	@Test
	void unCamionSinPosicionNiRutaIgualSeLista() {
		CamionSeguimientoDTO dto = SeguimientoMapper.toDTO(new SeguimientoCamionResponse(
				new CamionResponse(2L, 11L, "AC456EF", 2.5, 10.0, 1000.0, "DISPONIBLE"), null, null));

		assertEquals("Disponible", dto.estado());
		assertNull(dto.latitud());
		assertNull(dto.ultimaActualizacion());
		assertNull(dto.ruta());
	}

	@Test
	void unaRutaSinParadasTieneAvanceCero() {
		SeguimientoCamionResponse.Ruta ruta = new SeguimientoCamionResponse.Ruta(
				5L, "PLANIFICA", null, null, null, 0, 0, null, null);

		CamionSeguimientoDTO dto = SeguimientoMapper.toDTO(new SeguimientoCamionResponse(CAMION, null, ruta));

		assertEquals("Planificada", dto.ruta().estado());
		assertEquals(0, dto.ruta().avance());
		assertEquals(List.of(), dto.ruta().paradas());
	}
}
