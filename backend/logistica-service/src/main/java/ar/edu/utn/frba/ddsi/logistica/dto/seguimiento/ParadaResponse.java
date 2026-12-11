package ar.edu.utn.frba.ddsi.logistica.dto.seguimiento;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;

import java.time.LocalDateTime;

public record ParadaResponse(
        Integer orden,
        Long entregaId,
        String direccion,
        Double latitud,
        Double longitud,
        LocalDateTime horarioEstimadoLlegada,
        EstadoEntrega estado
) {}
