package ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;


@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class Usuario {
    private Long id;
    private String  username;
    private String  contrasena;
    private List<Permiso> permisos;
    private Rol rol;

    public boolean noContienePermiso(Permiso permiso){
        return !permisos.contains(permiso);
    }
    public boolean contienePermiso(Permiso permiso){
        return permisos.contains(permiso);
    }
}
