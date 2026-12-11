package ar.edu.utn.frba.ddsi.autenticacion.models.entities;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.List;


@Getter
@AllArgsConstructor
public class Servicio {
	private String nombre;
	private List<Permiso> permisos;
	private final Rol rol = Rol.SERVICIO;
}
