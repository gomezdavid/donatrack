package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;

import java.util.ArrayList;
import java.util.List;

public class UsuarioMapper {

    // la contraseña no se devuelve nunca (el campo queda en null para no romper a los que lo leen)
    public static UsuarioResponse toResponse(Usuario usuario){
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getUsername(),
                null,
                usuario.getRol(),
                usuario.getPermisos()
        );
    }

    public static UsuarioRequestCreate toRequest(
            UsuarioRequest request,
            Rol rol,
            List<Permiso> permisos
    ) {
        return new UsuarioRequestCreate(request.username(), request.contrasena(), rol, permisos);
    }

    public static Usuario toEntity(UsuarioResponse response){
        return new Usuario(
                response.id(),
                response.username(),
                response.contrasena(),
                response.permisos(),
                response.rol()
        );
    }
}
