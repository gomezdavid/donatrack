package ar.edu.utn.frba.ddsi.logistica.dto.entrega;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;

public record EntregaResponse (
        Long id,
        String deliveryCode,

        String direccion,
        Double latitud,
        Double longitud,

        Double pesoKg,
        Double volumenM3,
        Double cantidad,

        EstadoEntrega estado,
        CamionResponse camionResponsable,
        String motivoNoRecibida
){}