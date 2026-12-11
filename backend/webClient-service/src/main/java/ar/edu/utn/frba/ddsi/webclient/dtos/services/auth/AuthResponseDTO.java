package ar.edu.utn.frba.ddsi.webclient.dtos.services.auth;

import java.util.List;

public record AuthResponseDTO(
		String accessToken,
		String refreshToken,
		List<Permiso> permisos,
		String rol,
		Long id
) {}