package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.util.List;

// panel de impacto del donante. posicionRanking es null si no entro en el ultimo ranking
public record MetricasDonanteResponse(
        long totalDonaciones,
        long organizacionesAyudadas,
        long donacionesMesActual,
        long donacionesMesAnterior,
        String categoria,
        Integer posicionRanking,
        String periodoRanking,
        List<DonacionesPorMesResponse> evolucion
){}
