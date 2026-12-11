package ar.edu.utn.frba.ddsi.logistica.dto.ubicacion;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;

import java.time.LocalDateTime;

public record UbicacionResponse (
		CamionResponse camion,
		Double latitud,
		Double longitud,
		Double velocidad,
		LocalDateTime timestamp
)
{}
