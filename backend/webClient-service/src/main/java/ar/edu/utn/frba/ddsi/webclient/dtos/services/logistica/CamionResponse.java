package ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CamionResponse(
		Long id,
        Long usuarioId,
        String patente,
        Double altura,
        @JsonProperty("capacidadDevolumen") Double capacidadDeVolumen,
        Double capacidadDeCarga,
        String estadoCamion
) {
}
