package ar.edu.utn.frba.ddsi.logistica.dto.entrega;

public record RecepcionResponse(
		Long   id,
        Long   usuarioId,
        String estado,
        String razon,
        String mediaId
) {}
