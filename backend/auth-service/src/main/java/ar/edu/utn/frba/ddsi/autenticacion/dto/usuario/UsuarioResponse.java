package ar.edu.utn.frba.ddsi.autenticacion.dto.usuario;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;

import java.util.List;

// la contraseña no sale nunca de auth (ni hasheada)
public record UsuarioResponse(
        Long id,
        String username,
        Rol rol,
        List<Permiso> permisos
)
{}
