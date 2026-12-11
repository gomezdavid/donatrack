package ar.edu.utn.frba.ddsi.autenticacion.dto.auth;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;

import java.util.List;

public record AuthDTO(
	String accessToken,
	String refreshToken,
	List<Permiso> permisos,
	Rol rol,
	Long id
) {}