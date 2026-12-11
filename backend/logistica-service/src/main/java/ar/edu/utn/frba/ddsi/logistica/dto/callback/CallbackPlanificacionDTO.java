package ar.edu.utn.frba.ddsi.logistica.dto.callback;

public record CallbackPlanificacionDTO(
        String event_id,
        String event_type,
        String request_id,
        String timestamp,
        CallbackDataDTO data,
        CallbackErrorDTO error
) {}