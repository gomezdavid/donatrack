package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.RegisterDonante;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.Permiso;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.scopes.AccesoScope;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccessServiceTest {

    @Mock
    private ServerApiCaller serverApiCaller;

    @Mock
    private ClientApiCaller clientApiCaller;

    private AccessService accessService;

    @BeforeEach
    void setUp() {
        accessService = new AccessService(serverApiCaller, clientApiCaller);
        ReflectionTestUtils.setField(accessService, "donacionesUrl", "http://localhost:8080");
        ReflectionTestUtils.setField(accessService, "authServiceUrl", "http://localhost:8085");
    }

    @Test
    void loginPostsCredentialsToAuthEndpoint() {
        AuthResponseDTO auth = new AuthResponseDTO("access", "refresh", List.of(Permiso.CREAR_ALUMNOS), "DONANTE", 7L);
        when(serverApiCaller.postWithoutServiceToken(
                argThat((URI uri) -> uri != null && uri.getPath().equals("/auth/login")),
                any(Object.class),
                eq(AuthResponseDTO.class)
        )).thenReturn(auth);

        AuthResponseDTO result = accessService.login(new LoginRequest("user@test.com", "pass"));

        assertEquals(auth, result);

        ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
        verify(serverApiCaller).postWithoutServiceToken(
                argThat((URI uri) -> uri.getPath().equals("/auth/login")),
                body.capture(),
                eq(AuthResponseDTO.class)
        );
        assertEquals(new UsuarioRequest("user@test.com", "pass"), body.getValue());
    }

    @Test
    void registerHumanoMapsToApiDonanteRequest() {
        UsuarioResponse user = new UsuarioResponse(42L, "juan@test.com", "secret123", "DONANTE", null);
        DonanteResponse created = new DonanteResponse(
                10L, "Juan", "Perez", null, null, null, null, null, null, null, "HUMANO", "35123456", user
        );
        when(serverApiCaller.post(
                argThat((URI uri) -> uri != null && uri.getPath().equals("/donantes")),
                any(Object.class),
                eq(DonanteResponse.class)
        )).thenReturn(created);

        // el formulario se arma en AccesoScope (el borrador de la sesion) y el service lo manda tal cual
        RegisterDonante form = new RegisterDonante(
                "humano", "Juan", "Perez", LocalDate.of(1990, 1, 1), "Femenino",
                null, null, null,
                "juan@test.com", "35123456", null,
                "Buenos Aires", "Av. Siempre Viva 742",
                new UsuarioRequest("juan@test.com", "secret123")
        );
        AccesoScope draft = new AccesoScope();
        draft.setDonData(form);

        DonanteResponse result = accessService.register(draft.toHumanoRequest());

        assertEquals(created, result);

        ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
        verify(serverApiCaller).post(
                argThat((URI uri) -> uri.getPath().equals("/donantes")),
                body.capture(),
                eq(DonanteResponse.class)
        );
        DonanteRequestCreate donanteReq = (DonanteRequestCreate) body.getValue();
        assertEquals("HUMANO", donanteReq.tipoDonante());
        assertEquals("Juan", donanteReq.nombre());
        assertEquals("Perez", donanteReq.apellido());
        assertEquals("35123456", donanteReq.documento());
        assertEquals("juan@test.com", donanteReq.mail());
        assertEquals(new UsuarioRequest("juan@test.com", "secret123"), donanteReq.usuario());
        assertEquals(Boolean.FALSE, donanteReq.bienvenida());
        assertNull(donanteReq.razonSocial());
        assertEquals(new DireccionRequest("Buenos Aires", "Av Siempre Viva", 742L), donanteReq.direccion());
    }

    @Test
    void registerJuridicoMapsToApiDonanteRequest() {
        UsuarioResponse user = new UsuarioResponse(99L, "empresa@test.com", "empresaPass", "DONANTE", null);
        DonanteResponse created = new DonanteResponse(
                11L, null, null, null, null,
                "Fundación Solidaria S.A.", "EMPRESA", "ALIMENTO",
                null, null, "JURIDICO", "30-12345678-9", user
        );
        when(serverApiCaller.post(
                argThat((URI uri) -> uri != null && uri.getPath().equals("/donantes")),
                any(Object.class),
                eq(DonanteResponse.class)
        )).thenReturn(created);

        RegisterDonante form = new RegisterDonante(
                "juridico", null, null, null, null,
                "Fundación Solidaria S.A.", "EMPRESA", "ALIMENTO",
                "empresa@test.com", null, "30-12345678-9",
                "Ciudad Autónoma de Buenos Aires", "Corrientes 500",
                new UsuarioRequest("empresa@test.com", "empresaPass")
        );
        AccesoScope draft = new AccesoScope();
        draft.setDonData(form);

        DonanteResponse result = accessService.register(draft.toJuridicoRequest());

        assertEquals(created, result);

        ArgumentCaptor<Object> body = ArgumentCaptor.forClass(Object.class);
        verify(serverApiCaller).post(
                argThat((URI uri) -> uri.getPath().equals("/donantes")),
                body.capture(),
                eq(DonanteResponse.class)
        );
        DonanteRequestCreate donanteReq = (DonanteRequestCreate) body.getValue();
        assertEquals("JURIDICO", donanteReq.tipoDonante());
        assertEquals("Fundación Solidaria S.A.", donanteReq.razonSocial());
        assertEquals("EMPRESA", donanteReq.tipoOrganizacion());
        assertEquals("ALIMENTO", donanteReq.rubro());
        assertEquals("30-12345678-9", donanteReq.documento());
        assertNull(donanteReq.nombre());
    }

    @Test
    void getRubrosReadsListFromBackend() {
        List<String> rubros = List.of("SALUD", "ROPAS");
        when(serverApiCaller.get(
                argThat((URI uri) -> uri != null && uri.getPath().equals("/donantes/rubros")),
                any(ParameterizedTypeReference.class)
        )).thenReturn(rubros);

        assertEquals(rubros, accessService.getRubros());
    }

    @Test
    void getTiposOrganizacionReadsListFromBackend() {
        List<String> tipos = List.of("ONG", "Fundación", "Empresa");
        when(serverApiCaller.get(
                argThat((URI uri) -> uri != null && uri.getPath().equals("/donantes/organizaciones")),
                any(ParameterizedTypeReference.class)
        )).thenReturn(tipos);

        assertEquals(tipos, accessService.getTiposOrganizacion());
    }
}
