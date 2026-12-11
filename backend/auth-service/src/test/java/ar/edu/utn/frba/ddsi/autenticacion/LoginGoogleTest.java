package ar.edu.utn.frba.ddsi.autenticacion;

import ar.edu.utn.frba.ddsi.autenticacion.dto.google.CuentaGoogle;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginDTO;
import ar.edu.utn.frba.ddsi.autenticacion.dto.google.GoogleLoginRequest;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ContrasenaHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ServicioHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.autenticacion.services.clients.GoogleClient;
import ar.edu.utn.frba.ddsi.autenticacion.services.clients.NotificacionesClient;
import ar.edu.utn.frba.ddsi.autenticacion.services.impl.AuthServiceImpl;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// google y notificaciones se simulan: lo que se prueba es como se decide con quien entra
class LoginGoogleTest {
	private static final String MAIL = "ana@gmail.com";
	private static final GoogleLoginRequest REQUEST = new GoogleLoginRequest("codigo", "http://localhost:8084/login/oauth2/code/google");

	private final JwtUtil jwtUtil = new JwtUtil("local-dev-jwt-secret-change-me-min-32-chars");
	private GoogleClient google;
	private NotificacionesClient notificaciones;
	private UsuariosRepository usuarios;
	private AuthServiceImpl service;

	@BeforeEach
	void setUp() {
		google = mock(GoogleClient.class);
		notificaciones = mock(NotificacionesClient.class);
		usuarios = mock(UsuariosRepository.class);
		service = new AuthServiceImpl(jwtUtil, mock(ServicioHandler.class), usuarios, google, notificaciones,
				new ContrasenaHandler(new BCryptPasswordEncoder()));
	}

	private void cuentaDeGoogle(boolean verificada) {
		when(google.cuenta(REQUEST.code(), REQUEST.redirectUri()))
				.thenReturn(new CuentaGoogle(MAIL, verificada, "Ana", "Perez"));
	}

	private void usuario(long id, String username, Rol rol) {
		Usuario usuario = Usuario.builder().username(username).contrasena("1234").permisos(List.of()).rol(rol).build();
		usuario.setId(id);
		when(usuarios.findByIdAndActivoTrue(id)).thenReturn(Optional.of(usuario));
	}

	@Test
	void unDonanteConEseMailEntraConSuUsuario() {
		cuentaDeGoogle(true);
		when(notificaciones.usuariosConMail(MAIL)).thenReturn(List.of(2L));
		usuario(2L, "ana_perez", Rol.DONANTE);

		GoogleLoginDTO resultado = service.loginGoogle(REQUEST);

		assertTrue(resultado.registrado());
		assertEquals(Rol.DONANTE, resultado.sesion().rol());
		assertEquals(2L, resultado.sesion().id());
		// el token es el mismo que el del login comun
		assertEquals("ana_perez", jwtUtil.parsearClaims(resultado.sesion().accessToken()).getSubject());
	}

	@Test
	void unMailQueNoTenemosVuelveConLosDatosParaElRegistro() {
		cuentaDeGoogle(true);
		when(notificaciones.usuariosConMail(MAIL)).thenReturn(List.of());

		GoogleLoginDTO resultado = service.loginGoogle(REQUEST);

		assertFalse(resultado.registrado());
		assertNull(resultado.sesion());
		assertEquals(MAIL, resultado.mail());
		assertEquals("Ana", resultado.nombre());
		assertEquals("Perez", resultado.apellido());
	}

	@Test
	void elAdministradorNoEntraConGoogle() {
		cuentaDeGoogle(true);
		when(notificaciones.usuariosConMail(MAIL)).thenReturn(List.of(1L));
		usuario(1L, "admin", Rol.ADMINISTRADOR);

		assertFalse(service.loginGoogle(REQUEST).registrado());
	}

	@Test
	void unMailSinVerificarNoEntra() {
		cuentaDeGoogle(false);

		assertThrows(UnauthorizedException.class, () -> service.loginGoogle(REQUEST));
	}

	@Test
	void siHayDosCuentasConEseMailNoSeElige() {
		cuentaDeGoogle(true);
		when(notificaciones.usuariosConMail(MAIL)).thenReturn(List.of(2L, 7L));
		usuario(2L, "ana_perez", Rol.DONANTE);
		usuario(7L, "comedor_ana", Rol.BENEFICIARIO);

		assertThrows(BusinessException.class, () -> service.loginGoogle(REQUEST));
	}
}
