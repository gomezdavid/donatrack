package ar.edu.utn.frba.ddsi.webclient.config;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.services.AccessService;
import ar.edu.utn.frba.ddsi.webclient.utils.JwtClaimsReader;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.Filter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// a diferencia de los otros tests de controllers, aca va la cadena de filtros de spring security
// entera: csrf, cabeceras, logout por POST y la clave de las metricas
@SpringBootTest(properties = "METRICS_PASSWORD=clave-de-prueba")
class SeguridadWebTest {
	private static final Pattern CAMPO_CSRF = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"");

	@Autowired
	private WebApplicationContext context;

	@MockitoBean
	private AccessService accessService;

	@MockitoBean
	private JwtClaimsReader jwtClaimsReader;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		Filter seguridad = context.getBean("springSecurityFilterChain", Filter.class);
		mockMvc = MockMvcBuilders.webAppContextSetup(context).addFilters(seguridad).build();
	}

	// el token que thymeleaf mete en el form, como lo veria el navegador
	private String tokenDelLogin(MockHttpSession session) throws Exception {
		String html = mockMvc.perform(get("/acceso/login").session(session))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
		Matcher token = CAMPO_CSRF.matcher(html);
		assertTrue(token.find(), "el form de login no trae el campo _csrf");
		return token.group(1);
	}

	private void entraUnDonante() {
		when(accessService.login(any(LoginRequest.class)))
				.thenReturn(new AuthResponseDTO("at", "rt", List.of(), "DONANTE", 10L));
		when(jwtClaimsReader.leerClaims(anyString()))
				.thenReturn(Jwts.claims(Map.of(JwtClaimsReader.CLAIM_ROL, "DONANTE")));
		UsuarioResponse user = new UsuarioResponse(10L, "ana@test.com", null, "DONANTE", null);
		when(accessService.getDonante(10L)).thenReturn(new DonanteResponse(
				10L, "Ana", "Perez", null, null, null, null, null, null, null, "HUMANO", "12345678", user));
	}

	@Test
	void unPostSinElTokenSeRechazaYNoLlegaAlLogin() throws Exception {
		mockMvc.perform(post("/acceso/login").param("username", "ana@test.com").param("password", "secreta1"))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/acceso/login?vencida=true"));

		verify(accessService, never()).login(any());
	}

	@Test
	void conElTokenDelFormularioElLoginAndaYCambiaElIdDeSesion() throws Exception {
		entraUnDonante();
		MockHttpSession session = new MockHttpSession();
		String token = tokenDelLogin(session);
		String idAntes = session.getId();

		mockMvc.perform(post("/acceso/login").session(session)
						.param("username", "ana@test.com")
						.param("password", "secreta1")
						.param("_csrf", token))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/donante"));

		assertNotEquals(idAntes, session.getId());
		assertNotNull(session.getAttribute("accessToken"));
	}

	@Test
	void elLogoutEsPorPostConToken() throws Exception {
		entraUnDonante();
		MockHttpSession session = new MockHttpSession();
		String token = tokenDelLogin(session);
		mockMvc.perform(post("/acceso/login").session(session)
				.param("username", "ana@test.com").param("password", "secreta1").param("_csrf", token));

		// por GET ya no cierra la sesion
		mockMvc.perform(get("/acceso/logout").session(session))
				.andExpect(status().isMethodNotAllowed());
		assertNotNull(session.getAttribute("rol"));

		mockMvc.perform(post("/acceso/logout").session(session).param("_csrf", token))
				.andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/home"));
		assertTrue(session.isInvalid());
	}

	@Test
	void conSesionElLogoutDeLaBarraEsUnFormConToken() throws Exception {
		entraUnDonante();
		MockHttpSession session = new MockHttpSession();
		String token = tokenDelLogin(session);
		mockMvc.perform(post("/acceso/login").session(session)
				.param("username", "ana@test.com").param("password", "secreta1").param("_csrf", token));

		String html = mockMvc.perform(get("/legal").session(session))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);

		int inicio = html.indexOf("action=\"/acceso/logout\"");
		assertTrue(inicio >= 0, "la barra no tiene el form de logout");
		String form = html.substring(inicio, html.indexOf("</form>", inicio));
		assertTrue(CAMPO_CSRF.matcher(form).find(), "el form de logout no lleva el token");
		assertFalse(html.contains("href=\"/acceso/logout\""));
	}

	@Test
	void lasPaginasMandanLasCabecerasDeSeguridad() throws Exception {
		mockMvc.perform(get("/acceso/login"))
				.andExpect(status().isOk())
				.andExpect(header().string("Content-Security-Policy", containsString("frame-ancestors 'none'")))
				.andExpect(header().string("Content-Security-Policy", containsString("object-src 'none'")))
				.andExpect(header().string("X-Frame-Options", "DENY"))
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
				.andExpect(content().string(containsString("name=\"_csrf\"")));
	}

	@Test
	void elHealthEsPublicoYLasMetricasPidenLaClave() throws Exception {
		mockMvc.perform(get("/actuator/health"))
				.andExpect(status().isOk());

		mockMvc.perform(get("/actuator/prometheus"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/actuator/prometheus").header("Authorization", basic("prometheus", "otra")))
				.andExpect(status().isUnauthorized());

		int conClave = mockMvc.perform(get("/actuator/prometheus").header("Authorization", basic("prometheus", "clave-de-prueba")))
				.andReturn().getResponse().getStatus();
		// en los tests spring no levanta el registro de prometheus (404), lo que importa es que pasa
		assertTrue(conClave != 401 && conClave != 403, "con la clave no deberia rechazarlo: " + conClave);
	}

	private static String basic(String usuario, String clave) {
		return "Basic " + Base64.getEncoder().encodeToString((usuario + ":" + clave).getBytes(StandardCharsets.UTF_8));
	}
}
