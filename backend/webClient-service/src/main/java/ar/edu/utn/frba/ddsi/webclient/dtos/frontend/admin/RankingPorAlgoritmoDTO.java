package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

import java.util.List;

public record RankingPorAlgoritmoDTO(
        String algoritmo,
        List<AsignacionAlternativaDTO> necesidades
) {
}
