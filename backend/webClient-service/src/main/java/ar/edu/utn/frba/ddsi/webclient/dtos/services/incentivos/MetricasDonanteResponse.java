package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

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
        List<DonacionesPorMes> evolucion
) {
    // periodo en formato yyyy-MM
    public record DonacionesPorMes(String periodo, long cantidad) {}

    // la barra mas alta del grafico, para escalar las demas
    public long maximoMensual() {
        return evolucion == null ? 0 : evolucion.stream().mapToLong(DonacionesPorMes::cantidad).max().orElse(0);
    }
}
