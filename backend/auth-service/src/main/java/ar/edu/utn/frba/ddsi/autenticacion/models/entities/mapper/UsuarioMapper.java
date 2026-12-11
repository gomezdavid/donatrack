package ar.edu.utn.frba.ddsi.autenticacion.models.entities.mapper;

import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.*;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;

public class UsuarioMapper {

    public static UsuarioResponse toResponse(Usuario usuario){
        return new UsuarioResponse(
                usuario.getId(),
                usuario.getUsername(),
                usuario.getRol(),
                usuario.getPermisos()
        );
    }

    public static Usuario toEntity(UsuarioRequest request){
        return new Usuario(
                request.username(),
                request.contrasena(),
                request.permisos(),
                request.rol()
        );
    }
}
