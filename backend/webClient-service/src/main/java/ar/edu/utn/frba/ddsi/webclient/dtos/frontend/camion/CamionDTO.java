package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion;



import java.time.LocalDateTime;
import java.util.List;

// latitud, longitud y timeStamp vienen en null si el camion todavia no reporto su posicion
public record CamionDTO(
		Long id,
		String patente,
		Double latitud,
		Double longitud,
		Double velocidad,
		LocalDateTime timeStamp,
		List<PedidoDTO> pedidos
) {}
