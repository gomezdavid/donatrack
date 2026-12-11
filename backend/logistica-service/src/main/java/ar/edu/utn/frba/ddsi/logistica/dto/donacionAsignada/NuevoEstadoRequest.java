package ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoSubDonacion;

import java.time.LocalDateTime;

public record NuevoEstadoRequest(
        LocalDateTime  timeStamp,
        EstadoSubDonacion estado,
        String      razon,
        String     imagen,
        Long    usuarioId
) {}
