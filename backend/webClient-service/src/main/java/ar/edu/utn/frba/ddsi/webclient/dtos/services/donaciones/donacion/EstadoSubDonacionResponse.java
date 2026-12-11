package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

public record EstadoSubDonacionResponse(
		Long   id,
        Long   usuarioId,
        String estado,
        String razon,
        String mediaId
) {}
