package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.GoogleLoginDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.services.AccessService;
import ar.edu.utn.frba.ddsi.webclient.utils.JwtClaimsReader;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;

// el ida y vuelta con google se simula: auth-service (AccessService) devuelve lo que
// devolveria despues de canjear el codigo
@SpringBootTest(properties = "google.client-id=cliente-de-prueba")
class GoogleLoginTest {
	private static final String VUELTA = "/login/oauth2/code/google";

	@Autowired
	private WebApplicationContext context;

	@MockitoBean
	private AccessService accessService;

	@MockitoBean
	private JwtClaimsReader jwtClaimsReader;

	private MockMvc mockMvc;
	private MockHttpSession session;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
		session = new MockHttpSession();
	}

	private void irAGoogle() throws Exception {
		mockMvc.perform(get("/acceso/google").session(session));
	}

	private String state() {
		return (String) session.getAttribute("googleState");
	}

	@Test
	void elLoginMuestraElBotonDeGoogle() throws Exception {
		mockMvc.perform(get("/acceso/login"))
				.andExpect(content().string(containsString("Continuar con Google")));
	}

	@Test
	void mandaAGoogleConElClientIdYUnState() throws Exception {
		mockMvc.perform(get("/acceso/google").session(session))
				.andExpect(header().string("Location", startsWith("https://accounts.google.com/o/oauth2/v2/auth?")))
				.andExpect(header().string("Location", containsString("client_id=cliente-de-prueba")))
				.andExpect(header().string("Location", containsString("scope=openid%20email%20profile")));

		assertTrue(state() != null && !state().isBlank());
	}

	@Test
	void unaVueltaQueNoEmpezamosNosotrosNoEntra() throws Exception {
		irAGoogle();

		mockMvc.perform(get(VUELTA).param("code", "c").param("state", "otro").session(session))
				.andExpect(redirectedUrl("/acceso/login?google=vencido"));

		verify(accessService, never()).loginGoogle(anyString(), anyString());
	}

	@Test
	void siCancelaEnGoogleVuelveAlLogin() throws Exception {
		irAGoogle();

		mockMvc.perform(get(VUELTA).param("error", "access_denied").param("state", state()).session(session))
				.andExpect(redirectedUrl("/acceso/login?google=cancelado"));
	}

	@Test
	void unDonanteRegistradoEntraDirecto() throws Exception {
		AuthResponseDTO sesion = new AuthResponseDTO("at", "rt", List.of(), "DONANTE", 10L);
		when(accessService.loginGoogle("codigo", "http://localhost:8084/login/oauth2/code/google"))
				.thenReturn(new GoogleLoginDTO(true, sesion, "juan@gmail.com", "Juan", "Perez"));
		when(jwtClaimsReader.leerClaims("at"))
				.thenReturn(Jwts.claims(Map.of(JwtClaimsReader.CLAIM_ROL, "DONANTE", "sub", "juan_perez")));
		UsuarioResponse usuario = new UsuarioResponse(10L, "juan_perez", "x", "DONANTE", null);
		when(accessService.getDonante(10L)).thenReturn(new DonanteResponse(
				10L, "Juan", "Perez", null, null, null, null, null, null, null, "HUMANO", "35123456", usuario));
		irAGoogle();

		mockMvc.perform(get(VUELTA).param("code", "codigo").param("state", state()).session(session))
				.andExpect(redirectedUrl("/donante"))
				.andExpect(request().sessionAttribute("userId", 10L))
				.andExpect(request().sessionAttribute("rol", "DONANTE"))
				.andExpect(request().sessionAttribute("accessToken", "at"));
	}

	@Test
	void sinCuentaVaAlRegistroConLosDatosDeGoogleYNoPideContrasena() throws Exception {
		when(accessService.loginGoogle(anyString(), anyString()))
				.thenReturn(new GoogleLoginDTO(false, null, "juan@gmail.com", "Juan", "Perez"));
		irAGoogle();

		mockMvc.perform(get(VUELTA).param("code", "codigo").param("state", state()).session(session))
				.andExpect(redirectedUrl("/acceso/register/donante"));

		mockMvc.perform(get("/acceso/register/donante").session(session))
				.andExpect(content().string(containsString("Estás creando tu cuenta con Google")))
				.andExpect(content().string(containsString("value=\"juan@gmail.com\" readonly")))
				.andExpect(content().string(containsString("value=\"Juan\"")))
				.andExpect(content().string(not(containsString("Datos de acceso"))));

		// pasar a entidad no pierde lo de google
		mockMvc.perform(get("/acceso/register/beneficiario").param("clear", "").session(session));
		mockMvc.perform(get("/acceso/register/beneficiario").session(session))
				.andExpect(content().string(containsString("value=\"juan@gmail.com\" readonly")));
	}

	@Test
	void elRegistroConGoogleUsaElMailDeGoogleYEntraSolo() throws Exception {
		when(accessService.loginGoogle(anyString(), anyString()))
				.thenReturn(new GoogleLoginDTO(false, null, "juan@gmail.com", "Juan", "Perez"));
		UsuarioResponse usuario = new UsuarioResponse(42L, "juan@gmail.com", "x", "DONANTE", null);
		when(accessService.register(any(DonanteRequestCreate.class))).thenReturn(new DonanteResponse(
				42L, "Juan", "Perez", null, null, null, null, null, null, null, "HUMANO", "35123456", usuario));
		when(accessService.login(any(LoginRequest.class)))
				.thenReturn(new AuthResponseDTO("at", "rt", List.of(), "DONANTE", 42L));
		when(jwtClaimsReader.leerClaims(anyString()))
				.thenReturn(Jwts.claims(Map.of(JwtClaimsReader.CLAIM_ROL, "DONANTE")));
		irAGoogle();
		mockMvc.perform(get(VUELTA).param("code", "codigo").param("state", state()).session(session));

		// aunque toquen el mail en el formulario, vale el que verifico google
		mockMvc.perform(post("/acceso/register/donante").session(session)
						.param("tipo", "humano")
						.param("nombre", "Juan")
						.param("apellido", "Perez")
						.param("documentoHumano", "35123456")
						.param("mail", "otro@mail.com")
						.param("provincia", "Buenos Aires")
						.param("direccion", "Av Siempre Viva 742"))
				.andExpect(redirectedUrl("/donante"))
				.andExpect(request().sessionAttribute("userId", 42L));

		ArgumentCaptor<DonanteRequestCreate> alta = ArgumentCaptor.forClass(DonanteRequestCreate.class);
		verify(accessService).register(alta.capture());
		assertEquals("juan@gmail.com", alta.getValue().mail());
		assertEquals("juan@gmail.com", alta.getValue().usuario().username());
		assertFalse(alta.getValue().usuario().contrasena().isBlank());

		// entra con la contraseña que genero el sistema, sin que la persona la sepa
		ArgumentCaptor<LoginRequest> login = ArgumentCaptor.forClass(LoginRequest.class);
		verify(accessService).login(login.capture());
		assertEquals(alta.getValue().usuario().contrasena(), login.getValue().password());

		// terminado el registro, el formulario vuelve a ser el comun
		mockMvc.perform(get("/acceso/register/donante").session(session))
				.andExpect(content().string(containsString("Datos de acceso")));
	}
}
