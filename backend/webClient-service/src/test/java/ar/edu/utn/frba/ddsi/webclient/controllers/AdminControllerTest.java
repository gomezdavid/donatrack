package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.EstadoSubDonacionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.PuntajeResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.CoincidenciaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.AsignacionPedidoRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador.ImportacionConfirmResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.importador.ImportacionFilaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AdminControllerTest {

    @Autowired
    private WebApplicationContext context;

    @MockitoBean
    private ClientApiCaller caller;

    @MockitoBean
    private ServerApiCaller serverApiCaller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // /admin esta protegido por AdminRoleInterceptor: todas las requests van con sesion de admin
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .defaultRequest(get("/").sessionAttr("rol", "ADMINISTRADOR"))
                .build();
    }

    @Test
    void adminRendersDonantesTableWithSearchAndPagination() throws Exception {
        UsuarioResponse user = new UsuarioResponse(1L, "ana@mail.com", "x", "DONANTE", null);
        DonanteResponse donante = new DonanteResponse(
                10L, "Ana", "Perez", null, null, null, null, null, null, null, "HUMANO", "35123456", user
        );
        Pagina<DonanteResponse> donantes = new Pagina<>(List.of(donante), 1, 5, 12);
        Pagina<SubDonacionResponse> depositos = new Pagina<>(List.of(), 0, 5, 0);
        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenAnswer(inv -> {
                    URI uri = inv.getArgument(0);
                    return uri.toString().contains("subdonaciones") ? depositos : donantes;
                });

        mockMvc.perform(get("/admin")
                        .param("seccion", "registrar")
                        .param("page", "1")
                        .param("size", "5")
                        .param("q", "ana"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Nombre / Razón social")))
                .andExpect(content().string(containsString("Ana Perez")))
                .andExpect(content().string(containsString("ana@mail.com")))
                .andExpect(content().string(containsString("DNI/CUIT")))
                .andExpect(content().string(containsString("35123456")))
                .andExpect(content().string(containsString("value=\"5\" selected")))
                .andExpect(content().string(containsString("…")))
                .andExpect(content().string(containsString("q=ana")));
    }

    @Test
    void adminRendersEmptyStateWhenNoDonantes() throws Exception {
        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenReturn(new Pagina<>(List.of(), 0, 10, 0));

        mockMvc.perform(get("/admin").param("seccion", "registrar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No se encontraron donantes")));
    }

    @Test
    void defaultRenderShowsHumanoFieldsOnly() throws Exception {
        mockMvc.perform(get("/admin").param("seccion", "registrar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Persona humana")))
                .andExpect(content().string(containsString("name=\"nombre\"")))
                .andExpect(content().string(containsString("name=\"apellido\"")))
                .andExpect(content().string(containsString("name=\"fechaNacimiento\"")))
                .andExpect(content().string(containsString("min=\"1900-01-01\"")))
                .andExpect(content().string(containsString("name=\"genero\"")))
                .andExpect(content().string(not(containsString("name=\"razonSocial\""))))
                .andExpect(content().string(not(containsString("name=\"rubro\""))));
    }

    @Test
    void juridicoRenderShowsJuridicoFieldsOnly() throws Exception {
        mockMvc.perform(get("/admin").param("seccion", "registrar").param("tipo", "JURIDICO"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"razonSocial\"")))
                .andExpect(content().string(containsString("name=\"tipoOrganizacion\"")))
                .andExpect(content().string(containsString("name=\"rubro\"")))
                .andExpect(content().string(not(containsString("name=\"nombre\""))))
                .andExpect(content().string(not(containsString("name=\"fechaNacimiento\""))));
    }

    @Test
    void crearDonantePostsDonanteWithEmbeddedUsuario() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), eq(DonanteResponse.class)))
                .thenReturn(new DonanteResponse(
                        10L, "Ana", "Perez", null, null, null, null, null, null, null, "HUMANO", "35123456", null
                ));

        mockMvc.perform(post("/admin/donantes")
                        .param("tipoDonante", "HUMANO")
                        .param("documento", "35123456")
                        .param("email", "ana@test.com")
                        .param("contrasena", "secret12")
                        .param("direccion", "Av. Siempre Viva 742, Buenos Aires")
                        .param("nombre", "Ana")
                        .param("apellido", "Perez")
                        .param("fechaNacimiento", "1990-01-01")
                        .param("genero", "Femenino"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=registrar&exito=registro"));

        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(caller).post(any(URI.class), bodyCaptor.capture(), eq(DonanteResponse.class));
        DonanteRequestCreate donanteReq = (DonanteRequestCreate) bodyCaptor.getValue();

        assertEquals("HUMANO", donanteReq.tipoDonante());
        assertEquals("35123456", donanteReq.documento());
        assertEquals("ana@test.com", donanteReq.mail());
        assertEquals("Ana", donanteReq.nombre());
        assertEquals("Perez", donanteReq.apellido());
        assertEquals(new UsuarioRequest("ana@test.com", "secret12"), donanteReq.usuario());
        assertNull(donanteReq.razonSocial());
        assertNull(donanteReq.tipoOrganizacion());
        assertNull(donanteReq.rubro());
        // la direccion se carga como "calle y numero, provincia"
        assertEquals(new DireccionRequest("Buenos Aires", "Av. Siempre Viva", 742L), donanteReq.direccion());
    }

    @Test
    void crearDonanteConFechaAnteriorA1900DevuelveError() throws Exception {
        mockMvc.perform(post("/admin/donantes")
                        .param("tipoDonante", "HUMANO")
                        .param("documento", "35123456")
                        .param("email", "ana@test.com")
                        .param("contrasena", "secret12")
                        .param("direccion", "Av. Siempre Viva 742")
                        .param("nombre", "Ana")
                        .param("apellido", "Perez")
                        .param("fechaNacimiento", "1899-12-31")
                        .param("genero", "Femenino"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=registrar&error=registro"));

        verify(caller, never()).post(any(URI.class), any(Object.class), any(Class.class));
    }

    @Test
    void crearDonanteMenorDeEdadDevuelveError() throws Exception {
        mockMvc.perform(post("/admin/donantes")
                        .param("tipoDonante", "HUMANO")
                        .param("documento", "35123456")
                        .param("email", "ana@test.com")
                        .param("contrasena", "secret12")
                        .param("direccion", "Av. Siempre Viva 742")
                        .param("nombre", "Ana")
                        .param("apellido", "Perez")
                        .param("fechaNacimiento", LocalDate.now().minusYears(10).toString())
                        .param("genero", "Femenino"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=registrar&error=registro"));

        verify(caller, never()).post(any(URI.class), any(Object.class), any(Class.class));
    }

    @Test
    void adminRendersDepositosSectionFromApi() throws Exception {
        Pagina<DonanteResponse> donantes = new Pagina<>(List.of(), 0, 5, 0);
        SubCategoriaResponse subCategoria = new SubCategoriaResponse(3L, null, "Enlatados", "UNIDADES");
        SubDonacionResponse sub = new SubDonacionResponse(
                7L, 1L, null, subCategoria, "Deposito", LocalDate.of(2026, 10, 1),
                4.0, 0.5, 0.5, null, null, 10L, "Ana Perez", LocalDate.of(2026, 12, 12), null, null, null
        );
        Pagina<SubDonacionResponse> depositos = new Pagina<>(List.of(sub), 0, 5, 3);
        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenAnswer(inv -> {
                    URI uri = inv.getArgument(0);
                    return uri.toString().contains("subdonaciones") ? depositos : donantes;
                });

        mockMvc.perform(get("/admin").param("seccion", "depositos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Perez")))
                .andExpect(content().string(containsString("Enlatados")))
                .andExpect(content().string(containsString("4.0 UNIDADES")))
                .andExpect(content().string(containsString("12/12/2026")))
                .andExpect(content().string(containsString("seccion=depositos")))
                .andExpect(content().string(containsString("data-estado-select")))
                .andExpect(content().string(containsString("Vencida")));
    }

    @Test
    void adminRendersEmptyDepositosState() throws Exception {
        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenReturn(new Pagina<>(List.of(), 0, 10, 0));

        mockMvc.perform(get("/admin").param("seccion", "depositos"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No hay donaciones en el deposito")));
    }

    @Test
    void cambiarEstadoSubDonacionPost() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), eq(Void.class)))
                .thenReturn(null);

        mockMvc.perform(post("/admin/donaciones/subdonaciones/7/estado")
                        .sessionAttr("userId", 1L)
                        .param("estado", "Vencido")
                        .param("razon", "vencida hace 5 dias")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=depositos&page=1&size=5&exito=estado"));

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(caller).post(uriCaptor.capture(), bodyCaptor.capture(), eq(Void.class));

        assertTrue(uriCaptor.getValue().toString().contains("/donaciones/subdonaciones/7/estado"));
        EstadoSubDonacionRequest request = (EstadoSubDonacionRequest) bodyCaptor.getValue();
        assertEquals(Long.valueOf(1L), request.usuarioId());
        assertEquals("Vencido", request.estado());
        assertEquals("vencida hace 5 dias", request.razon());
    }

    @Test
    void cambiarEstadoSinUsuarioEnSesionDevuelveError() throws Exception {
        mockMvc.perform(post("/admin/donaciones/subdonaciones/7/estado")
                        .param("estado", "Vencido")
                        .param("razon", "x"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=depositos&page=0&size=10&error=estado"));

        verify(caller, never()).post(any(URI.class), any(Object.class), any(Class.class));
    }

    @Test
    void adminRendersAsignacionesSectionFromApi() throws Exception {
        Pagina<DonanteResponse> donantes = new Pagina<>(List.of(), 0, 10, 0);
        Pagina<SubDonacionResponse> depositos = new Pagina<>(List.of(), 0, 10, 0);

        PuntajeResponse recomendado = new PuntajeResponse(7L, 70L, "Fideos para el comedor", "Comedor Esperanza", 0.9);
        PuntajeResponse alternativa = new PuntajeResponse(8L, 80L, "Fideos para merienda", "Escuela Rural", 0.6);
        RankingResponse ranking = new RankingResponse(
                1L, 5L, "Fideos secos", "KG", 50.0, "Juan Perez",
                LocalDate.of(2026, 10, 1), List.of(recomendado, alternativa), null);
        Pagina<RankingResponse> asignaciones = new Pagina<>(List.of(ranking), 0, 10, 1);

        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenAnswer(inv -> {
                    URI uri = inv.getArgument(0);
                    if (uri.toString().contains("algoritmos")) {
                        return List.of("COMPATIBILIDAD_SEMANTICA", "PRIORIDAD_SUBATENDIDOS");
                    }
                    if (uri.toString().contains("asignaciones")) return asignaciones;
                    return uri.toString().contains("subdonaciones") ? depositos : donantes;
                });

        mockMvc.perform(get("/admin").param("seccion", "asignar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Fideos secos")))
                .andExpect(content().string(containsString("Comedor Esperanza")))
                .andExpect(content().string(containsString("Fideos para el comedor")))
                .andExpect(content().string(containsString("Ver otras")))
                .andExpect(content().string(containsString("Escuela Rural")))
                .andExpect(content().string(containsString("/admin/asignaciones/matchmaking")));
    }

    @Test
    void adminRendersBothRankingsWhenNoCoincidenceForTodos() throws Exception {
        Pagina<DonanteResponse> donantes = new Pagina<>(List.of(), 0, 10, 0);
        Pagina<SubDonacionResponse> depositos = new Pagina<>(List.of(), 0, 10, 0);

        PuntajeResponse semantica = new PuntajeResponse(7L, 70L, "Fideos comedor", "Comedor Esperanza", 0.9);
        PuntajeResponse prioridad = new PuntajeResponse(8L, 80L, "Arroz escuela", "Escuela Rural", 0.7);
        CoincidenciaResponse porSemantica = new CoincidenciaResponse("COMPATIBILIDAD_SEMANTICA", List.of(semantica));
        CoincidenciaResponse porPrioridad = new CoincidenciaResponse("PRIORIDAD_SUBATENDIDOS", List.of(prioridad));
        RankingResponse ranking = new RankingResponse(
                1L, 5L, "Fideos secos", "KG", 50.0, "Juan Perez",
                LocalDate.of(2026, 10, 1), List.of(),
                new Pagina<>(List.of(porSemantica, porPrioridad), 0, 2, 1));
        Pagina<RankingResponse> asignaciones = new Pagina<>(List.of(ranking), 0, 10, 1);

        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenAnswer(inv -> {
                    URI uri = inv.getArgument(0);
                    if (uri.toString().contains("algoritmos")) {
                        return List.of("COMPATIBILIDAD_SEMANTICA", "PRIORIDAD_SUBATENDIDOS");
                    }
                    if (uri.toString().contains("asignaciones")) return asignaciones;
                    return uri.toString().contains("subdonaciones") ? depositos : donantes;
                });

        mockMvc.perform(get("/admin").param("seccion", "asignar").param("algoritmo", "TODOS"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Sin coincidencias en ambos algoritmos")))
                .andExpect(content().string(containsString("Compatibilidad semantica:")))
                .andExpect(content().string(containsString("Prioridad a subatendidos:")))
                .andExpect(content().string(containsString("Comedor Esperanza")))
                .andExpect(content().string(containsString("Escuela Rural")))
                .andExpect(content().string(containsString("No asignable")));
    }

    @Test
    void adminShowsNoAsignableWhenAlgorithmHasNoRecommendations() throws Exception {
        Pagina<DonanteResponse> donantes = new Pagina<>(List.of(), 0, 10, 0);
        Pagina<SubDonacionResponse> depositos = new Pagina<>(List.of(), 0, 10, 0);

        RankingResponse ranking = new RankingResponse(
                1L, 5L, "Fideos secos", "KG", 50.0, "Juan Perez",
                LocalDate.of(2026, 10, 1), List.of(), null);
        Pagina<RankingResponse> asignaciones = new Pagina<>(List.of(ranking), 0, 10, 1);

        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenAnswer(inv -> {
                    URI uri = inv.getArgument(0);
                    if (uri.toString().contains("algoritmos")) {
                        return List.of("COMPATIBILIDAD_SEMANTICA", "PRIORIDAD_SUBATENDIDOS");
                    }
                    if (uri.toString().contains("asignaciones")) return asignaciones;
                    return uri.toString().contains("subdonaciones") ? depositos : donantes;
                });

        mockMvc.perform(get("/admin")
                        .param("seccion", "asignar")
                        .param("algoritmo", "COMPATIBILIDAD_SEMANTICA"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No asignable")))
                .andExpect(content().string(not(containsString("Ver otras"))));
    }

    @Test
    void adminFiltersRankingBySelectedAlgorithm() throws Exception {
        Pagina<DonanteResponse> donantes = new Pagina<>(List.of(), 0, 10, 0);
        Pagina<SubDonacionResponse> depositos = new Pagina<>(List.of(), 0, 10, 0);

        PuntajeResponse interseccion = new PuntajeResponse(7L, 70L, "Fideos comedor", "Comedor Esperanza", 0.9);
        PuntajeResponse soloPrioridad = new PuntajeResponse(8L, 80L, "Arroz escuela", "Escuela Rural", 0.7);
        CoincidenciaResponse porSemantica = new CoincidenciaResponse("COMPATIBILIDAD_SEMANTICA", List.of(interseccion));
        CoincidenciaResponse porPrioridad = new CoincidenciaResponse("PRIORIDAD_SUBATENDIDOS", List.of(soloPrioridad));
        RankingResponse ranking = new RankingResponse(
                1L, 5L, "Fideos secos", "KG", 50.0, "Juan Perez",
                LocalDate.of(2026, 10, 1), List.of(interseccion),
                new Pagina<>(List.of(porSemantica, porPrioridad), 0, 2, 1));
        Pagina<RankingResponse> asignaciones = new Pagina<>(List.of(ranking), 0, 10, 1);

        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenAnswer(inv -> {
                    URI uri = inv.getArgument(0);
                    if (uri.toString().contains("algoritmos")) {
                        return List.of("COMPATIBILIDAD_SEMANTICA", "PRIORIDAD_SUBATENDIDOS");
                    }
                    if (uri.toString().contains("asignaciones")) return asignaciones;
                    return uri.toString().contains("subdonaciones") ? depositos : donantes;
                });

        mockMvc.perform(get("/admin")
                        .param("seccion", "asignar")
                        .param("algoritmo", "PRIORIDAD_SUBATENDIDOS"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Escuela Rural")))
                .andExpect(content().string(not(containsString("Comedor Esperanza"))));
    }

    @Test
    void ejecutarMatchmakingPost() throws Exception {
        when(caller.post(any(URI.class), eq(Void.class))).thenReturn(null);

        mockMvc.perform(post("/admin/asignaciones/matchmaking")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=asignar&page=1&size=5&exito=matchmaking"));

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        verify(caller).post(uriCaptor.capture(), eq(Void.class));
        assertTrue(uriCaptor.getValue().toString().contains("/asignaciones/matchmaking"));
    }

    @Test
    void asignarSubDonacionPost() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), eq(Void.class))).thenReturn(null);

        mockMvc.perform(post("/admin/asignaciones/asignar")
                        .sessionAttr("userId", 42L)
                        .param("subDonacionId", "5")
                        .param("pedidoId", "70")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=asignar&page=1&size=5&exito=asignacion"));

        ArgumentCaptor<URI> uriCaptor = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(caller).post(uriCaptor.capture(), bodyCaptor.capture(), eq(Void.class));

        assertTrue(uriCaptor.getValue().toString().contains("/necesidades/70/subdonaciones"));
        AsignacionPedidoRequest request = (AsignacionPedidoRequest) bodyCaptor.getValue();
        assertEquals(Long.valueOf(42L), request.usuarioId());
        assertEquals(Long.valueOf(5L), request.subDonacionId());
    }

    @Test
    void asignarSinUsuarioEnSesionDevuelveError() throws Exception {
        mockMvc.perform(post("/admin/asignaciones/asignar")
                        .param("subDonacionId", "5")
                        .param("pedidoId", "70"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=asignar&page=0&size=10&error=asignacion"));

        verify(caller, never()).post(any(URI.class), any(Object.class), any(Class.class));
    }

    @Test
    void importarPreviewGuardaEnSesionYRenderizaTabla() throws Exception {
        ImportacionFilaDTO nueva = new ImportacionFilaDTO(
                0, "HUMANA", "DNI", "35123456", "Ana Perez", "ana@mail.com", "+54 11 1111-1111", "NUEVO");
        ImportacionFilaDTO existente = new ImportacionFilaDTO(
                1, "JURIDICA", "CUIT", "30-12345678-9", "Fundacion Sol", "info@sol.org", "+54 11 2222-2222", "EXISTENTE");

        when(caller.postMultipart(any(URI.class), any(String.class), any(String.class),
                any(byte[].class), any(MediaType.class), any(ParameterizedTypeReference.class)))
                .thenReturn(List.of(nueva, existente));

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "Donantes.csv", "text/csv", "contenido".getBytes());
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(multipart("/admin/importar/preview").file(archivo).session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=importar&page=0&size=10&exito=preview"));

        assertEquals(2, ((List<?>) session.getAttribute("importPreview")).size());

        mockMvc.perform(get("/admin").param("seccion", "importar").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Ana Perez")))
                .andExpect(content().string(containsString("ana@mail.com")))
                .andExpect(content().string(containsString("Fundacion Sol")))
                .andExpect(content().string(containsString("NUEVO")))
                .andExpect(content().string(containsString("EXISTENTE")))
                .andExpect(content().string(containsString("row-select")))
                .andExpect(content().string(containsString("Registrar seleccionados")));
    }

    @Test
    void importarConfirmarEnviaSeleccionadasYLasQuitaDeLaLista() throws Exception {
        ImportacionFilaDTO f0 = new ImportacionFilaDTO(0, "HUMANA", "DNI", "1", "A", "a@mail.com", "1", "NUEVO");
        ImportacionFilaDTO f1 = new ImportacionFilaDTO(1, "HUMANA", "DNI", "2", "B", "b@mail.com", "2", "NUEVO");

        when(caller.post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class)))
                .thenReturn(new ImportacionConfirmResponse(1, 0));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("importPreview", new ArrayList<>(List.of(f0, f1)));

        mockMvc.perform(post("/admin/importar/confirmar")
                        .session(session)
                        .param("selected", "0")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=importar&page=0&size=10&exito=import&creados=1&actualizados=0"));

        List<?> restantes = (List<?>) session.getAttribute("importPreview");
        assertEquals(1, restantes.size());
        assertEquals("B", ((ImportacionFilaDTO) restantes.get(0)).nombreRazonSocial());

        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(caller).post(any(URI.class), bodyCaptor.capture(), any(ParameterizedTypeReference.class));
        List<?> enviadas = (List<?>) bodyCaptor.getValue();
        assertEquals(1, enviadas.size());
        assertEquals(0, ((ImportacionFilaDTO) enviadas.get(0)).indice());
    }

    @Test
    void importarConfirmarMandaDeALotesYSumaLosConteos() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class)))
                .thenReturn(new ImportacionConfirmResponse(500, 0))
                .thenReturn(new ImportacionConfirmResponse(400, 100))
                .thenReturn(new ImportacionConfirmResponse(150, 50));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("importPreview", filasNuevas(1200));

        mockMvc.perform(post("/admin/importar/confirmar").session(session).param("todos", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=importar&page=0&size=10&exito=import&creados=1050&actualizados=150"));

        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        verify(caller, times(3)).post(any(URI.class), bodyCaptor.capture(), any(ParameterizedTypeReference.class));
        assertEquals(500, ((List<?>) bodyCaptor.getAllValues().get(0)).size());
        assertEquals(500, ((List<?>) bodyCaptor.getAllValues().get(1)).size());
        assertEquals(200, ((List<?>) bodyCaptor.getAllValues().get(2)).size());
        assertTrue(((List<?>) session.getAttribute("importPreview")).isEmpty());
    }

    @Test
    void importarConfirmarSiFallaUnLoteDejaLasFilasQueFaltan() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class)))
                .thenReturn(new ImportacionConfirmResponse(500, 0))
                .thenThrow(new RuntimeException("donaciones caido"));

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("importPreview", filasNuevas(1200));

        mockMvc.perform(post("/admin/importar/confirmar").session(session).param("todos", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=importar&page=0&size=10&error=lote&creados=500&actualizados=0"));

        verify(caller, times(2)).post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class));
        List<?> restantes = (List<?>) session.getAttribute("importPreview");
        assertEquals(700, restantes.size());
        assertEquals(500, ((ImportacionFilaDTO) restantes.get(0)).indice());
    }

    private List<ImportacionFilaDTO> filasNuevas(int cantidad) {
        List<ImportacionFilaDTO> filas = new ArrayList<>();
        for (int i = 0; i < cantidad; i++)
            filas.add(new ImportacionFilaDTO(i, "HUMANA", "DNI", String.valueOf(i), "N" + i, "n" + i + "@mail.com", "1", "NUEVO"));
        return filas;
    }

    @Test
    void importarConfirmarSinSeleccionDevuelveError() throws Exception {
        ImportacionFilaDTO f0 = new ImportacionFilaDTO(0, "HUMANA", "DNI", "1", "A", "a@mail.com", "1", "NUEVO");

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("importPreview", new ArrayList<>(List.of(f0)));

        mockMvc.perform(post("/admin/importar/confirmar").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=importar&page=0&size=10&error=seleccion"));

        verify(caller, never()).post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class));
        assertEquals(1, ((List<?>) session.getAttribute("importPreview")).size());
    }

    @Test
    void importarQuitarRemueveSinPersistir() throws Exception {
        ImportacionFilaDTO f0 = new ImportacionFilaDTO(0, "HUMANA", "DNI", "1", "A", "a@mail.com", "1", "NUEVO");
        ImportacionFilaDTO f1 = new ImportacionFilaDTO(1, "HUMANA", "DNI", "2", "B", "b@mail.com", "2", "NUEVO");

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("importPreview", new ArrayList<>(List.of(f0, f1)));

        mockMvc.perform(post("/admin/importar/quitar").session(session).param("selected", "1"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=importar&page=0&size=10&exito=quitar"));

        List<?> restantes = (List<?>) session.getAttribute("importPreview");
        assertEquals(1, restantes.size());
        assertEquals("A", ((ImportacionFilaDTO) restantes.get(0)).nombreRazonSocial());

        verify(caller, never()).post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class));
    }

    @Test
    void importarDescartarLimpiaLaSesion() throws Exception {
        ImportacionFilaDTO f0 = new ImportacionFilaDTO(0, "HUMANA", "DNI", "1", "A", "a@mail.com", "1", "NUEVO");

        MockHttpSession session = new MockHttpSession();
        session.setAttribute("importPreview", new ArrayList<>(List.of(f0)));

        mockMvc.perform(post("/admin/importar/descartar").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=importar&page=0&size=10&exito=descartar"));

        assertNull(session.getAttribute("importPreview"));
    }

    @Test
    void importarSinPreviewMuestraPantallaDeSubida() throws Exception {
        mockMvc.perform(get("/admin").param("seccion", "importar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"importar-form\"")))
                .andExpect(content().string(containsString("id=\"dropzone\"")))
                .andExpect(content().string(not(containsString("Registrar seleccionados"))));
    }

    @Test
    void camionesSeListanDesdeLogistica() throws Exception {
        CamionResponse camion = new CamionResponse(
                1L, 7L, "ABC123", 3.0, 12.0, 1500.0, "DISPONIBLE");
        Pagina<CamionResponse> camiones = new Pagina<>(List.of(camion), 0, 10, 1);

        when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
                .thenAnswer(inv -> {
                    URI uri = inv.getArgument(0);
                    return uri.toString().contains("/camiones")
                            ? camiones
                            : new Pagina<>(List.of(), 0, 10, 0);
                });

        mockMvc.perform(get("/admin").param("seccion", "camiones"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("id=\"camion-form\"")))
                .andExpect(content().string(containsString("ABC123")))
                .andExpect(content().string(containsString("DISPONIBLE")))
                .andExpect(content().string(containsString("data-usuario-id=\"7\"")))
                .andExpect(content().string(containsString("Editar")))
                .andExpect(content().string(containsString("Eliminar")));
    }

    @Test
    void crearCamionEnviaDatosALogistica() throws Exception {
        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        when(caller.post(any(URI.class), bodyCaptor.capture(), any(Class.class))).thenReturn(null);

        mockMvc.perform(post("/admin/camiones")
                        .param("usuarioId", "9")
                        .param("patente", "ABC123")
                        .param("capacidadDeVolumen", "12.0")
                        .param("altura", "3.0")
                        .param("capacidadDeCarga", "1500.0")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=camiones&page=0&size=10&exito=camion"));

        CamionCreateRequest enviado = (CamionCreateRequest) bodyCaptor.getValue();
        assertEquals(9L, enviado.usuarioId().longValue());
        assertEquals("ABC123", enviado.patente());
        assertEquals(12.0, enviado.capacidadDeVolumen().doubleValue());
    }

    @Test
    void editarCamionEnviaDatosALogistica() throws Exception {
        ArgumentCaptor<Object> bodyCaptor = ArgumentCaptor.forClass(Object.class);
        when(caller.put(any(URI.class), bodyCaptor.capture(), any(Class.class))).thenReturn(null);

        mockMvc.perform(post("/admin/camiones/9/editar")
                        .param("capacidadDeVolumen", "20.0")
                        .param("altura", "2.5")
                        .param("capacidadDeCarga", "2000.0")
                        .param("page", "1")
                        .param("size", "5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=camiones&page=1&size=5&exito=camion"));

        CamionUpdateRequest enviado = (CamionUpdateRequest) bodyCaptor.getValue();
        assertEquals(9L, enviado.usuarioId().longValue());
        assertEquals(20.0, enviado.capacidadDeVolumen().doubleValue());
    }

    @Test
    void eliminarCamionLlamaLogistica() throws Exception {
        mockMvc.perform(post("/admin/camiones/9/eliminar")
                        .param("page", "0")
                        .param("size", "10"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=camiones&page=0&size=10&exito=camion"));

        verify(caller).delete(any(URI.class));
    }

    @Test
    void errorAlOperarCamionRedirigeConError() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), any(Class.class)))
                .thenThrow(new RuntimeException("logistica caida"));

        mockMvc.perform(post("/admin/camiones")
                        .param("usuarioId", "9")
                        .param("patente", "ABC123")
                        .param("capacidadDeVolumen", "12.0")
                        .param("altura", "3.0")
                        .param("capacidadDeCarga", "1500.0"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin?seccion=camiones&page=0&size=10&error=camion"));
    }
}
