package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion;

import java.time.LocalDateTime;

public record UbicacionDTO(
		Long id, Double latitud, Double longitud, Double velocidad, LocalDateTime timestamp
) {}
