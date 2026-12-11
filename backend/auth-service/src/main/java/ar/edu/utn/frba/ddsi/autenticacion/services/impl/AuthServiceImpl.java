package ar.edu.utn.frba.ddsi.autenticacion.services.impl;

import ar.edu.utn.frba.ddsi.autenticacion.dto.auth.AuthDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.auth.RefreshTokenDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.CuentaGoogle;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceRequest;
import ar.edu.utn.frba.ddsi.commons.auth.dto.ServiceResponse;
import ar.edu.utn.frba.ddsi.autenticacion.dto.UsuarioRequest;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ContrasenaHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Servicio;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ServicioHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.autenticacion.services.AuthService;
import ar.edu.utn.frba.ddsi.autenticacion.services.clients.GoogleClient;
import ar.edu.utn.frba.ddsi.autenticacion.services.clients.NotificacionesClient;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.UnauthorizedException;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {
	private final JwtUtil jwtUtil;
	private final ServicioHandler servicioHandler;
	private final UsuariosRepository repository;
	private final GoogleClient googleClient;
	private final NotificacionesClient notificacionesClient;
	private final ContrasenaHandler contrasenas;

	@Override
	public AuthDTO login(UsuarioRequest request) {
		// el mismo mensaje si no existe el usuario o si la clave esta mal: no damos pistas de cuales existen
		Usuario usuario = repository
				.findByUsernameAndActivoTrue(request.username())
				.orElseThrow(() -> new UnauthorizedException("Usuario o contraseña inválidos"));

		boolean estabaEnTextoPlano = !ContrasenaHandler.esHash(usuario.getContrasena());
		if(!contrasenas.verificar(request.contrasena(), usuario))
			throw new UnauthorizedException("Usuario o contraseña inválidos");
		if(estabaEnTextoPlano)
			repository.save(usuario);

		return sesion(usuario);
	}

	// el mail de la cuenta de google se busca entre los contactos de donantes y entidades.
	// el admin y el chofer no entran con google: siguen con usuario y contraseña
	@Override
	public GoogleLoginDTO loginGoogle(GoogleLoginRequest request) {
		CuentaGoogle cuenta = googleClient.cuenta(request.code(), request.redirectUri());

		if (cuenta.email() == null || !Boolean.TRUE.equals(cuenta.mailVerificado()))
			throw new UnauthorizedException("google no tiene verificado el mail de esa cuenta");

		List<Usuario> usuarios = notificacionesClient.usuariosConMail(cuenta.email()).stream()
				.map(repository::findByIdAndActivoTrue)
				.flatMap(Optional::stream)
				.filter(usuario -> usuario.getRol() == Rol.DONANTE || usuario.getRol() == Rol.BENEFICIARIO)
				.toList();

		if (usuarios.isEmpty())
			return GoogleLoginDTO.sinCuenta(cuenta);

		// no adivinamos a cual quiere entrar
		if (usuarios.size() > 1)
			throw new BusinessException("hay mas de una cuenta con el mail " + cuenta.email()
					+ ", entra con tu usuario y contraseña");

		return GoogleLoginDTO.conSesion(sesion(usuarios.getFirst()), cuenta);
	}

	@Override
	public ServiceResponse login(ServiceRequest request) {
		servicioHandler.validarServicio(request.nombre(), request.secret());
		Servicio servicio = servicioHandler.getServicio(request.nombre());

		return new ServiceResponse(jwtUtil.generarServiceToken(servicio.getNombre(), servicio.getPermisos(), servicio.getRol()));
	}

	@Override
	public AuthDTO refresh(RefreshTokenDTO request) {
		Claims claims = jwtUtil.parsearClaims(request.refreshToken());

		if (!JwtUtil.TYPE_REFRESH.equals(claims.get(JwtUtil.CLAIM_TYPE)))
			throw new BadRequestException("Error al actualizar token");

		Usuario usuario = getUsuario(claims.getSubject());

		return new AuthDTO(
				jwtUtil.generarAccessToken(usuario.getId(), usuario.getUsername(), usuario.getPermisos(), usuario.getRol()),
				request.refreshToken(),
				usuario.getPermisos(),
				usuario.getRol(),
				usuario.getId()
		);
	}

	private AuthDTO sesion(Usuario usuario) {
		return new AuthDTO(
				jwtUtil.generarAccessToken(usuario.getId(), usuario.getUsername(), usuario.getPermisos(), usuario.getRol()),
				jwtUtil.generarRefreshToken(usuario.getUsername()),
				usuario.getPermisos(),
				usuario.getRol(),
				usuario.getId()
		);
	}

	private Usuario getUsuario(String username){
		return repository
				.findByUsernameAndActivoTrue(username)
				.orElseThrow(()->new UnauthorizedException("el usuario no existe"));
	}
}
