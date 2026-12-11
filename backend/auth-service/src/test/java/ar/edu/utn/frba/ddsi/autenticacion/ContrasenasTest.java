package ar.edu.utn.frba.ddsi.autenticacion;

import ar.edu.utn.frba.ddsi.autenticacion.config.MigradorContrasenas;
import ar.edu.utn.frba.ddsi.autenticacion.config.SeederAdmin;
import ar.edu.utn.frba.ddsi.autenticacion.dto.UsuarioRequest;
import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.ContrasenaRequest;
import ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ContrasenaHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.ServicioHandler;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.autenticacion.models.repositories.UsuariosRepository;
import ar.edu.utn.frba.ddsi.autenticacion.services.clients.GoogleClient;
import ar.edu.utn.frba.ddsi.autenticacion.services.clients.NotificacionesClient;
import ar.edu.utn.frba.ddsi.autenticacion.services.impl.AuthServiceImpl;
import ar.edu.utn.frba.ddsi.autenticacion.services.impl.UsuarioServiceImpl;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.commons.exceptions.UnauthorizedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.lang.reflect.RecordComponent;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// las contraseñas se guardan con bcrypt y las viejas en texto plano se migran sin que nadie note el cambio
class ContrasenasTest {
	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
	private final ContrasenaHandler contrasenas = new ContrasenaHandler(encoder);
	private final JwtUtil jwtUtil = new JwtUtil("test-secret-key-for-jwt-hs256-must-be-at-least-32-bytes-long");
	private UsuariosRepository usuarios;
	private AuthServiceImpl auth;

	@BeforeEach
	void setUp() {
		usuarios = mock(UsuariosRepository.class);
		auth = new AuthServiceImpl(jwtUtil, mock(ServicioHandler.class), usuarios,
				mock(GoogleClient.class), mock(NotificacionesClient.class), contrasenas);
	}

	private Usuario usuario(String username, String contrasenaGuardada) {
		Usuario usuario = Usuario.builder().username(username).contrasena(contrasenaGuardada)
				.permisos(new ArrayList<>()).rol(Rol.DONANTE).build();
		usuario.setId(5L);
		when(usuarios.findByUsernameAndActivoTrue(username)).thenReturn(Optional.of(usuario));
		when(usuarios.findByIdAndActivoTrue(5L)).thenReturn(Optional.of(usuario));
		return usuario;
	}

	@Test
	void entraConLaClaveHasheada() {
		usuario("ana", encoder.encode("secreta1"));

		assertNotNull(auth.login(new UsuarioRequest("ana", "secreta1")).accessToken());
	}

	@Test
	void conLaClaveMalOUnUsuarioQueNoExisteElMensajeEsElMismo() {
		usuario("ana", encoder.encode("secreta1"));

		UnauthorizedException claveMal = assertThrows(UnauthorizedException.class,
				() -> auth.login(new UsuarioRequest("ana", "otra")));
		UnauthorizedException noExiste = assertThrows(UnauthorizedException.class,
				() -> auth.login(new UsuarioRequest("nadie", "otra")));
		assertEquals(claveMal.getMessage(), noExiste.getMessage());
	}

	@Test
	void unaClaveVieja_enTextoPlano_entraYQuedaHasheada() {
		Usuario ana = usuario("ana", "secreta1");

		auth.login(new UsuarioRequest("ana", "secreta1"));

		assertTrue(ContrasenaHandler.esHash(ana.getContrasena()));
		assertTrue(encoder.matches("secreta1", ana.getContrasena()));
		verify(usuarios).save(ana);
	}

	@Test
	void alArrancarSeMigranLasClavesEnTextoPlanoYLasHasheadasNoSeTocan() {
		String hash = encoder.encode("yaestaba");
		Usuario vieja = Usuario.builder().username("vieja").contrasena("1234").build();
		Usuario nueva = Usuario.builder().username("nueva").contrasena(hash).build();
		when(usuarios.findAll()).thenReturn(List.of(vieja, nueva));

		new MigradorContrasenas(usuarios, contrasenas).run(null);

		assertTrue(encoder.matches("1234", vieja.getContrasena()));
		assertEquals(hash, nueva.getContrasena());
	}

	@Test
	void elAltaYElCambioDeClaveGuardanElHash() {
		UsuarioServiceImpl servicio = new UsuarioServiceImpl(usuarios, contrasenas);
		ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);

		servicio.create(new ar.edu.utn.frba.ddsi.autenticacion.dto.usuario.UsuarioRequest(
				"juan", "clave123", Rol.DONANTE, List.of()));
		verify(usuarios).save(guardado.capture());
		assertNotEquals("clave123", guardado.getValue().getContrasena());
		assertTrue(encoder.matches("clave123", guardado.getValue().getContrasena()));

		Usuario ana = usuario("ana", encoder.encode("vieja123"));
		assertThrows(BusinessException.class, () -> servicio.cambiarContrasena(5L, new ContrasenaRequest("mal", "nueva123")));
		servicio.cambiarContrasena(5L, new ContrasenaRequest("vieja123", "nueva123"));
		assertTrue(encoder.matches("nueva123", ana.getContrasena()));
	}

	@Test
	void lasRespuestasNoTraenLaContrasena() {
		List<String> campos = Arrays.stream(UsuarioResponse.class.getRecordComponents())
				.map(RecordComponent::getName).toList();

		assertFalse(campos.contains("contrasena"));
	}

	@Test
	void sinClaveConfiguradaElSeederNoCreaAlAdmin() {
		SeederAdmin seeder = new SeederAdmin(usuarios, contrasenas);
		ReflectionTestUtils.setField(seeder, "username", "admin");
		ReflectionTestUtils.setField(seeder, "contrasena", "");

		seeder.run(null);

		verify(usuarios, never()).save(any());
	}

	@Test
	void elSeederGuardaLaClaveDelAdminHasheada() {
		SeederAdmin seeder = new SeederAdmin(usuarios, contrasenas);
		ReflectionTestUtils.setField(seeder, "username", "admin");
		ReflectionTestUtils.setField(seeder, "contrasena", "admin-local-1");
		ArgumentCaptor<Usuario> guardado = ArgumentCaptor.forClass(Usuario.class);

		seeder.run(null);

		verify(usuarios).save(guardado.capture());
		assertEquals(Rol.ADMINISTRADOR, guardado.getValue().getRol());
		assertTrue(encoder.matches("admin-local-1", guardado.getValue().getContrasena()));
	}
}
