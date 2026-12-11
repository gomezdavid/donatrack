package ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica;

public record CamionCreateRequest(
        Long usuarioId,
        String patente,
        Double capacidadDeVolumen,
        Double altura,
        Double capacidadDeCarga
) {
}
