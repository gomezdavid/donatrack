package ar.edu.utn.frba.ddsi.logistica.dto.camion;

public record CamionCreateRequest(
        Long   usuarioId,
        String patente,
        Double capacidadDeVolumen,
        Double altura,
        Double capacidadDeCarga
)
{}
