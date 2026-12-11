package ar.edu.utn.frba.ddsi.webclient.dtos.services.auth;

public record GoogleLoginRequest(
		String code,
		String redirectUri
) {}
