package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;

import java.time.LocalDate;

public record RegisterDonante(
		String tipo, // humano o juridico

		String nombre,
		String apellido,
		LocalDate fechaNacimiento,
		String genero,

		// persona jurídica
		String razonSocial,
		String tipoOrganizacion,
		String rubro,

		// compartido
		String mail,

		String documentoHumano,
		String documentoJuridico,

		String provincia,
		String direccion,

		UsuarioRequest usuario
)
{
	public RegisterDonante(){
		this(
				"humano", null, null, null, null,null,
				null, null,null,null,null,null,
				null,new UsuarioRequest("","")
		);
	}
}