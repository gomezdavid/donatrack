package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario;

public record AuthDTO(
	String accessToken,
	String refreshToken
) {}