package ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica;


import java.time.LocalDateTime;

public record UbicacionResponse(
		CamionResponse camion,
		Double latitud,
		Double longitud,
		Double velocidad,
		LocalDateTime timestamp
)
{
	public Long camionId() {
		return camion.id();
	}
}
