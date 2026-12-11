package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.admin;

public record CamionDTO(
        Long usuarioId,
        String patente,
        Double altura,
        Double capacidadDeVolumen,
        Double capacidadDeCarga,
        String estadoCamion
) {
}
