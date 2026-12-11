package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

public record RankingDTO(
        Long id,
        String nombre,
        Integer misionesCumplidas,
        String mes
) {
}