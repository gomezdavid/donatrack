package ar.edu.utn.frba.ddsi.logistica.dto.camion;

public record CamionUpdateRequest(
        Long   usuarioId,
        Double capacidadDeVolumen,
        Double altura,
        Double capacidadDeCarga
) {}