package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion;

import java.util.List;

public record CoincidenciaResponse(
		String algoritmo,
		List<PuntajeResponse> necesidades
) {}
