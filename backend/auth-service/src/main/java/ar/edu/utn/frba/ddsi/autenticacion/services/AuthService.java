package ar.edu.utn.frba.ddsi.autenticacion.services;

import ar.edu.utn.frba.ddsi.autenticacion.dto.auth.AuthDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.auth.RefreshTokenDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceResponse;
import ar.edu.utn.frba.ddsi.autenticacion.dto.UsuarioRequest;

public interface AuthService {
	AuthDTO login(UsuarioRequest request);

	ServiceResponse login(ServiceRequest request);

	AuthDTO refresh(RefreshTokenDTO request);

	GoogleLoginDTO loginGoogle(GoogleLoginRequest request);
}
