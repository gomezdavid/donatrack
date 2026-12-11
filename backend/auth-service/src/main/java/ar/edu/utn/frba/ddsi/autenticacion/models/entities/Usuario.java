package ar.edu.utn.frba.ddsi.autenticacion.models.entities;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.autenticacion.models.Autoincremental;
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
@Entity
@Table(name = "usuario")
public class Usuario extends Autoincremental {

    @Column(name = "username")
    private String  username;

    @Column(name = "contrasena")
    private String  contrasena;

    @Enumerated(EnumType.STRING)
    @ElementCollection()
    @CollectionTable(name = "usuario_permiso",
            joinColumns = @JoinColumn(name = "usuario_id",referencedColumnName="id")
    )
    @Column(name = "permiso")
    private List<Permiso> permisos;

    @Column(name = "rol")
    @Enumerated(EnumType.STRING)
    private Rol rol;
}
