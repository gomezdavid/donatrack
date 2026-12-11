package ar.edu.utn.frba.ddsi.notificaciones.events.dto;
import java.time.LocalDateTime;

public record EntregaRealizadaEvent(
        Long entregaId,
        Long entidadBeneficiariaId,
        Long donanteId,
        LocalDateTime fechaEntrega,
        String camionPatente,
        Double cantidad
) {}
