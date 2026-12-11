package ar.edu.utn.frba.ddsi.autenticacion.controllers;

import ar.edu.utn.frba.ddsi.autenticacion.dto.auth.AuthDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.auth.RefreshTokenDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceResponse;
import ar.edu.utn.frba.ddsi.autenticacion.dto.UsuarioRequest;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.autenticacion.services.AuthService;
import lombok.AllArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@AllArgsConstructor
@RestController
@RequestMapping("/auth")
public class AuthController {
	private final AuthService service;

	@PostMapping("/service")
	public ServiceResponse serviceToken(
			@RequestBody ServiceRequest request
	) {
		validar(request);
		return service.login(request);
	}

	@PostMapping("/login")
	public AuthDTO login(@RequestBody UsuarioRequest request){
		validar(request);
		return service.login(request);
	}

	@PostMapping("/refresh")
	public AuthDTO refresh(@RequestBody RefreshTokenDTO request){
		validar(request);
		return service.refresh(request);
	}

	//TODO agregar el logout

	@PostMapping("/google")
	public GoogleLoginDTO loginGoogle(@RequestBody GoogleLoginRequest request){
		validar(request);
		return service.loginGoogle(request);
	}

	private void validar(GoogleLoginRequest request) {
		if(request.code() == null || request.code().isBlank())
			throw new BadRequestException("el codigo de google es obligatorio");
		if(request.redirectUri() == null || request.redirectUri().isBlank())
			throw new BadRequestException("la redirect uri es obligatoria");
	}

	private void validar(RefreshTokenDTO request) {
		if(request.refreshToken() == null || request.refreshToken().isBlank())
			throw new BadRequestException("el refresh token es obligatorio");
	}

	void validar(UsuarioRequest request) {
		if(request.username() == null || request.username().isBlank())
			throw new BadRequestException("el username es obligatorio");
		if(request.contrasena() == null || request.contrasena().isBlank())
			throw new BadRequestException("la contraseña es obligatoria");
	}

	private void validar(ServiceRequest request) {
		if(request.nombre() == null || request.nombre().isBlank())
			throw new BadRequestException("invalid request");
		if(request.secret() == null || request.secret().isBlank())
			throw new BadRequestException("invalid request");
	}
}
