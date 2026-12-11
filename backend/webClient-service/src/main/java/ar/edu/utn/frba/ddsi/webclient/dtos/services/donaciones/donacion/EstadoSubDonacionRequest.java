package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;


public record EstadoSubDonacionRequest(
        Long   usuarioId,
        String estado,
        String razon
) {}
