package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario;


import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.Permiso;

import java.util.List;

public record UsuarioRequestCreate (
		String username,
		String contrasena,
		String rol,
		List<Permiso> permisos
)
{}
