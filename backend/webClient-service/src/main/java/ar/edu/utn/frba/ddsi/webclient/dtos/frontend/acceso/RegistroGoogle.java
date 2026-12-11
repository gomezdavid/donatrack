package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso;

// alguien que entro con google y todavia no tiene cuenta. el mail ya lo verifico google, asi
// que no se deja cambiar; usuario y contraseña no se le piden: el usuario es el mail y la
// contraseña la genera el sistema (despues entra con el boton de google)
public record RegistroGoogle(
		String mail,
		String nombre,
		String apellido,
		String contrasena
) {}
