package ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica;

public record CamionUpdateRequest(
        Long usuarioId,
        Double capacidadDeVolumen,
        Double altura,
        Double capacidadDeCarga
) {
}
