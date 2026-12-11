package ar.edu.utn.frba.ddsi.logistica.dto.entrega;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;

public record ConfirmarEntregaRequest(
        EstadoEntrega estado,
        String razon,
        String imagen
) {}
