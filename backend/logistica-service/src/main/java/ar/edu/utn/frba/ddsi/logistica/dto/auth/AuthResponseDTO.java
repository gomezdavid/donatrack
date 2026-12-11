package ar.edu.utn.frba.ddsi.logistica.dto.auth;

import java.util.List;

public record AuthResponseDTO(
		String accessToken,
		String refreshToken,
		List<Permiso> permisos,
		String rol,
		Long id
) {}