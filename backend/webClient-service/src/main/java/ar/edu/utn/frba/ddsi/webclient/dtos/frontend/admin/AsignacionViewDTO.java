package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

import java.util.List;

public record AsignacionViewDTO(
        Long subDonacionId,
        String donanteNombre,
        String categoria,
        String unidad,
        Double cantidad,
        Long pedidoId,
        String recomendado,
        String recomendadoDetalle,
        double puntaje,
        List<AsignacionAlternativaDTO> alternativas,
        List<RankingPorAlgoritmoDTO> rankingsPorAlgoritmo
) {
}
