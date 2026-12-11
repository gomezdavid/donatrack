package ar.edu.utn.frba.ddsi.donaciones.dto.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;

import java.util.List;

public record CoincidenciaResponse(
		TipoAlgoritmo algoritmo,
		List<PuntajeResponse> necesidades // maximo 10 elementos
) {}
