package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.time.YearMonth;
import java.util.List;

// los tres primeros del ultimo ranking mensual guardado (periodo null si todavia no hay)
public record DestacadosResponse(
        YearMonth periodo,
        List<DonanteDestacadoResponse> top
) {}
