package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

public record EntregaNoSatisfactoriaEvent(
        Long entregaId,
        Long entidadBeneficiariaId,
        Long donanteId,
        String motivo,
        boolean replanificable
) {}
