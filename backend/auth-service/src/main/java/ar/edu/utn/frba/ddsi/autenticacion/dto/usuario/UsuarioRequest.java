package ar.edu.utn.frba.ddsi.autenticacion.dto.usuario;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;

import java.util.List;

public record UsuarioRequest (
		String username,
		String contrasena,
		Rol rol,
		List<Permiso> permisos
)
{}
