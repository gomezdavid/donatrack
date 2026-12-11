package ar.edu.utn.frba.ddsi.donaciones.dto.usuario;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;

import java.util.List;

public record UsuarioResponse(
        Long id,
        String username,
        String contrasena,
        Rol rol,
        List<Permiso> permisos
)
{}
