package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.exceptions.InvalidCredentialsException;
import ar.edu.utn.frba.ddsi.webclient.services.AccessService;
import ar.edu.utn.frba.ddsi.webclient.utils.JwtClaimsReader;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AccessControllerTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private AccessService accessService;

    // el login lee el rol del JWT para guardarlo en la sesion; en los tests no hay token real
    @MockitoBean
    private JwtClaimsReader jwtClaimsReader;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    private void tokenConRol(String rol) {
        when(jwtClaimsReader.leerClaims(anyString())).thenReturn(Jwts.claims(java.util.Map.of(JwtClaimsReader.CLAIM_ROL, rol)));
    }

    @Test
    void loginGetRendersForm() throws Exception {
        mockMvc.perform(get("/acceso/login"))
                .andExpect(status().isOk());
    }

    @Test
    void registerGetRendersDropdownListsFromService() throws Exception {
        when(accessService.getTiposEntidad()).thenReturn(List.of("COMEDOR"));
        when(accessService.getTiposOrganizacion()).thenReturn(List.of("ONG", "Fundación"));
        when(accessService.getRubros()).thenReturn(List.of("SALUD", "ROPAS"));

        // el registro se separo en una pantalla para donantes y otra para entidades
        mockMvc.perform(get("/acceso/register"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso/register/donante"));

        mockMvc.perform(get("/acceso/register/donante"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"ONG\"")))
                .andExpect(content().string(containsString("value=\"Fundación\"")))
                .andExpect(content().string(containsString("value=\"SALUD\"")))
                .andExpect(content().string(containsString("value=\"ROPAS\"")));

        mockMvc.perform(get("/acceso/register/beneficiario"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("value=\"COMEDOR\"")));
    }

    @Test
    void loginDonorRedirectsToDonantePanel() throws Exception {
        AuthResponseDTO auth = new AuthResponseDTO("at", "rt", List.of(), "DONANTE", 10L);
        when(accessService.login(any(LoginRequest.class))).thenReturn(auth);
        tokenConRol("DONANTE");

        UsuarioResponse user = new UsuarioResponse(10L, "user@test.com", "pass", "DONANTE", null);
        DonanteResponse donante = new DonanteResponse(
                10L, "Juan", "Perez", null, null, null, null, null, null, null, "HUMANO", "12345678", user
        );
        when(accessService.getDonante(10L)).thenReturn(donante);

        mockMvc.perform(post("/acceso/login")
                        .param("username", "user@test.com")
                        .param("password", "pass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante"))
                .andExpect(request().sessionAttribute("userId", 10L))
                .andExpect(request().sessionAttribute("userName", "user@test.com"))
                .andExpect(request().sessionAttribute("rol", "DONANTE"));
    }

    @Test
    void loginAdministradorRedirectsToAdmin() throws Exception {
        AuthResponseDTO auth = new AuthResponseDTO("at", "rt", List.of(), "ADMINISTRADOR", 42L);
        when(accessService.login(any(LoginRequest.class))).thenReturn(auth);
        tokenConRol("ADMINISTRADOR");

        mockMvc.perform(post("/acceso/login")
                        .param("username", "admin@test.com")
                        .param("password", "pass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin"))
                .andExpect(request().sessionAttribute("userId", 42L))
                .andExpect(request().sessionAttribute("userName", "admin@test.com"));
    }

    @Test
    void loginBeneficiarioRedirectsToBeneficiarioPanel() throws Exception {
        AuthResponseDTO auth = new AuthResponseDTO("at", "rt", List.of(), "BENEFICIARIO", 5L);
        when(accessService.login(any(LoginRequest.class))).thenReturn(auth);
        tokenConRol("BENEFICIARIO");

        UsuarioResponse user = new UsuarioResponse(5L, "benef@test.com", "pass", "BENEFICIARIO", null);
        BeneficiarioResponse beneficiario = new BeneficiarioResponse(
                5L, "COMEDOR", "Razón Social", new DireccionDTO("Calle 1", 0.0, 0.0), user
        );
        when(accessService.getBeneficiario(5L)).thenReturn(beneficiario);

        mockMvc.perform(post("/acceso/login")
                        .param("username", "benef@test.com")
                        .param("password", "pass"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/beneficiario"))
                .andExpect(request().sessionAttribute("beneficiario", beneficiario))
                .andExpect(request().sessionAttribute("rol", "BENEFICIARIO"));
    }

    @Test
    void loginErrorRedirectsWithParam() throws Exception {
        when(accessService.login(any(LoginRequest.class))).thenThrow(new InvalidCredentialsException());

        mockMvc.perform(post("/acceso/login")
                        .param("username", "bad@test.com")
                        .param("password", "wrong"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso/login?error=true"));
    }

    @Test
    void registerDonanteRedirectsAndSetsSession() throws Exception {
        UsuarioResponse user = new UsuarioResponse(42L, "juan@test.com", "x", "DONANTE", null);
        DonanteResponse donante = new DonanteResponse(
                10L, "Juan", "Perez", null, null, null, null, null, null, null, "HUMANO", "35123456", user
        );
        when(accessService.register(any(DonanteRequestCreate.class))).thenReturn(donante);
        when(accessService.login(any(LoginRequest.class)))
                .thenReturn(new AuthResponseDTO("at", "rt", List.of(), "DONANTE", 42L));
        tokenConRol("DONANTE");

        mockMvc.perform(post("/acceso/register/donante")
                        .param("tipo", "humano")
                        .param("nombre", "Juan")
                        .param("apellido", "Perez")
                        .param("documentoHumano", "35123456")
                        .param("mail", "juan@test.com")
                        .param("provincia", "Buenos Aires")
                        .param("direccion", "Av Siempre Viva 742")
                        .param("usuario.username", "juan@test.com")
                        .param("usuario.contrasena", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/donante"))
                .andExpect(request().sessionAttribute("userId", 10L))
                .andExpect(request().sessionAttribute("userName", "juan@test.com"))
                .andExpect(request().sessionAttribute("donanteNombre", "Juan Perez"));
    }

    @Test
    void registerDonanteErrorVuelveAlFormulario() throws Exception {
        when(accessService.register(any(DonanteRequestCreate.class))).thenThrow(new RuntimeException("registro caido"));

        mockMvc.perform(post("/acceso/register/donante")
                        .param("tipo", "humano")
                        .param("nombre", "Juan")
                        .param("provincia", "Buenos Aires")
                        .param("direccion", "Av Siempre Viva 742"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/acceso/register/donante"));
    }

    @Test
    void registerBeneficiarioRedirectsAndSetsSession() throws Exception {
        UsuarioResponse user = new UsuarioResponse(7L, "benef@test.com", "x", "BENEFICIARIO", null);
        BeneficiarioResponse beneficiario = new BeneficiarioResponse(
                7L, "COMEDOR", "Razón Social", new DireccionDTO("Calle 1", 0.0, 0.0), user
        );
        when(accessService.register(any(BeneficiarioRequestCreate.class))).thenReturn(beneficiario);
        when(accessService.login(any(LoginRequest.class)))
                .thenReturn(new AuthResponseDTO("at", "rt", List.of(), "BENEFICIARIO", 7L));
        tokenConRol("BENEFICIARIO");

        mockMvc.perform(post("/acceso/register/beneficiario")
                        .param("tipoEntidad", "COMEDOR")
                        .param("razon", "Razón Social")
                        .param("telefono", "+5491122334455")
                        .param("mail", "benef@test.com")
                        .param("provincia", "Buenos Aires")
                        .param("direccion", "Calle 1 100")
                        .param("usuario.username", "benef@test.com")
                        .param("usuario.contrasena", "secret123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/beneficiario"))
                .andExpect(request().sessionAttribute("beneficiario", beneficiario))
                .andExpect(request().sessionAttribute("rol", "BENEFICIARIO"));
    }

    @Test
    void logoutInvalidatesSessionAndRedirectsToHome() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("user", "testUser");

        // el logout ahora es por POST (con csrf, que en este test no esta porque no corre spring security)
        mockMvc.perform(post("/acceso/logout").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/home"));

        assertTrue(session.isInvalid());
    }
}
