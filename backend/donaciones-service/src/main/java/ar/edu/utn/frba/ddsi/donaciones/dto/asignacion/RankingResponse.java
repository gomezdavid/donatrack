package ar.edu.utn.frba.ddsi.donaciones.dto.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;

import java.time.LocalDate;
import java.util.List;

public record RankingResponse(
        Long id,
        Long subdonacionId,
        String subCategoria,
        String unidad,
        Double cantidad,
        String donanteNombre,
		LocalDate fechaAlta,
        List<PuntajeResponse> coincidencias, // maximo 10 elementos
        Pagina<CoincidenciaResponse> asignacionesAlgoritmos // maximo 10 elementos
) {}
