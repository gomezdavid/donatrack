package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;

public record RegisterBeneficiario(
		String tipoEntidad,
		String razon,
		String telefono,
		String mail,
		String direccion,
		UsuarioRequest usuario,
		String provincia,
		CoorDTO coordenada
) {
	public RegisterBeneficiario(){
		this(
				null, null, null, null, null, new UsuarioRequest("",""), null, null
		);
	}
}
