package ar.edu.utn.frba.ddsi.webclient.dtos.services.auth;

// registrado = el mail de google ya es de un donante o una entidad, y viene la sesion.
// si no, vienen los datos de la cuenta de google para precargar el registro
public record GoogleLoginDTO(
		Boolean registrado,
		AuthResponseDTO sesion,
		String mail,
		String nombre,
		String apellido
) {}
