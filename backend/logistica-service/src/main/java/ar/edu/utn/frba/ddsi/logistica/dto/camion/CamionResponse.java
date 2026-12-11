package ar.edu.utn.frba.ddsi.logistica.dto.camion;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;

public record CamionResponse (
		Long         id,
        Long         usuarioId,
        String       patente,
        Double       altura,
        Double       capacidadDevolumen,
        Double       capacidadDeCarga,
        EstadoCamion estadoCamion
){}
