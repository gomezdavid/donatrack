package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.time.LocalDateTime;


import java.time.LocalDateTime;

public record EntregaRealizadaEvent(
        Long entregaId,
        Long entidadBeneficiariaId,
        Long donanteId,
        LocalDateTime fechaEntrega,
        String camionPatente,
        Double cantidad
) {}
