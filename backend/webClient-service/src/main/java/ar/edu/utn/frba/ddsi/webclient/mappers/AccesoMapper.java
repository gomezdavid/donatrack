package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegisterBeneficiario;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegisterDonante;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;

public class AccesoMapper {

	public static UsuarioRequest toApiRequest(LoginRequest request) {
		return new UsuarioRequest(request.username(), request.password());
	}
}
