package ar.edu.utn.frba.ddsi.logistica.api;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionUpdateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.err.ErrorResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.util.List;

import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.services.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.services.clients.RouteGeneratorClient;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class CamionServiceApplicationTests {

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        MongoDePrueba.configurar(registry);
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CamionRepository camionRepository;

    @Autowired
    private ObjectMapper mapper;

    @MockitoBean
    private LogisticaEventPublisher eventPublisher;

    @MockitoBean
    private DonacionesClient donacionesClient;

    @MockitoBean
    private RouteGeneratorClient routeGeneratorClient;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        SesionDePrueba.comoAdministrador();
        var all = camionRepository.findAllByActivoTrue(PageRequest.of(0, Integer.MAX_VALUE)).getContent();
        List.copyOf(all).forEach(c -> camionRepository.delete(c.getId()));
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void crearCamion() throws Exception {
        CamionCreateRequest request = new CamionCreateRequest(
                1L, "ABC123", 50.0, 2.5, 1000.0
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.post("/camiones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andReturn();

        CamionResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                CamionResponse.class
        );

        assertEquals("ABC123", response.patente());
        assertEquals(50.0, response.capacidadDevolumen());
        assertEquals(2.5, response.altura());
        assertEquals(1000.0, response.capacidadDeCarga());
        assertEquals(EstadoCamion.DISPONIBLE, response.estadoCamion());
    }

    @Test
    void crearCamionPatenteDuplicada() throws Exception {
        Camion camionExistente = Camion.builder()
                .patente("ABC123")
                .capacidadDeVolumen(50.0)
                .altura(2.5)
                .capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE)
                .build();
        camionRepository.save(camionExistente);

        CamionCreateRequest request = new CamionCreateRequest(
                1L, "ABC123", 50.0, 2.5, 1000.0
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.post("/camiones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest())
                .andReturn();

        ErrorResponse error = mapper.readValue(
                result.getResponse().getContentAsString(),
                ErrorResponse.class
        );
        assertEquals("Ya existe un camion con esta patente", error.message());
    }

    @Test
    void crearCamionPatenteInvalida() throws Exception {
        CamionCreateRequest request = new CamionCreateRequest(
                1L, "INVALIDA", 50.0, 2.5, 1000.0
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.post("/camiones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest())
                .andReturn();

        ErrorResponse error = mapper.readValue(
                result.getResponse().getContentAsString(),
                ErrorResponse.class
        );
        assertEquals("La patente no es valida", error.message());
    }

    @Test
    void crearCamionAlturaInvalida() throws Exception {
        CamionCreateRequest request = new CamionCreateRequest(
                1L, "ABC123", 50.0, -1.0, 1000.0
        );

        mockMvc.perform(
                        MockMvcRequestBuilders.post("/camiones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());
    }

    @Test
    void findAllCamiones() throws Exception {
        camionRepository.save(Camion.builder()
                .patente("ABC123").capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE).build());
        camionRepository.save(Camion.builder()
                .patente("DEF456").capacidadDeVolumen(30.0).altura(2.0).capacidadDeCarga(500.0)
                .estado(EstadoCamion.DISPONIBLE).build());

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.get("/camiones")
                )
                .andExpect(status().isOk())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        assertTrue(json.contains("ABC123"));
        assertTrue(json.contains("DEF456"));
    }

    @Test
    void findCamionById() throws Exception {
        Camion camion = camionRepository.save(Camion.builder()
                .usuarioId(1000L)
                .patente("AAA111").capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE).build());

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.get("/camiones/" + camion.getUsuarioId())
                )
                .andExpect(status().isOk())
                .andReturn();

        CamionResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                CamionResponse.class
        );
        assertEquals("AAA111", response.patente());
    }

    @Test
    void findCamionByIdNotFound() throws Exception {
        mockMvc.perform(
                        MockMvcRequestBuilders.get("/camiones/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateCamion() throws Exception {
        Camion camion = camionRepository.save(Camion.builder()
                .usuarioId(2000L)
                .patente("ABC123").capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE).build());

        CamionUpdateRequest updateRequest = new CamionUpdateRequest(
                2000L, 60.0, 3.0, 1200.0
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.put("/camiones/" + camion.getUsuarioId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(updateRequest))
                )
                .andExpect(status().isOk())
                .andReturn();

        CamionResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                CamionResponse.class
        );
        assertEquals(60.0, response.capacidadDevolumen());
        assertEquals(3.0, response.altura());
        assertEquals(1200.0, response.capacidadDeCarga());
    }

    @Test
    void updateCamionCambiaUsuario() throws Exception {
        Camion camion = camionRepository.save(Camion.builder()
                .usuarioId(2100L)
                .patente("ABC123").capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE).build());

        CamionUpdateRequest updateRequest = new CamionUpdateRequest(
                2101L, 60.0, 3.0, 1200.0
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.put("/camiones/" + camion.getUsuarioId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(updateRequest))
                )
                .andExpect(status().isOk())
                .andReturn();

        CamionResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                CamionResponse.class
        );
        assertEquals(2101L, response.usuarioId());

        mockMvc.perform(
                        MockMvcRequestBuilders.get("/camiones/" + camion.getUsuarioId()))
                .andExpect(status().isNotFound());

        mockMvc.perform(
                        MockMvcRequestBuilders.get("/camiones/2101"))
                .andExpect(status().isOk())
                .andExpect(result2 -> result2.getResponse().getContentAsString().contains("ABC123"));
    }

    @Test
    void updateCamionUsuarioOcupado() throws Exception {
        Camion camionOrigen = camionRepository.save(Camion.builder()
                .usuarioId(2200L)
                .patente("ABC123").capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE).build());
        camionRepository.save(Camion.builder()
                .usuarioId(2201L)
                .patente("DEF456").capacidadDeVolumen(30.0).altura(2.0).capacidadDeCarga(500.0)
                .estado(EstadoCamion.DISPONIBLE).build());

        CamionUpdateRequest updateRequest = new CamionUpdateRequest(
                2201L, 60.0, 3.0, 1200.0
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.put("/camiones/" + camionOrigen.getUsuarioId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(updateRequest))
                )
                .andExpect(status().isBadRequest())
                .andReturn();

        ErrorResponse error = mapper.readValue(
                result.getResponse().getContentAsString(),
                ErrorResponse.class
        );
        assertEquals("El usuario ya tiene un camion activo", error.message());
    }

    @Test
    void deleteCamion() throws Exception {
        Camion camion = camionRepository.save(Camion.builder()
                .usuarioId(3000L)
                .patente("ABC123").capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE).build());

        mockMvc.perform(
                        MockMvcRequestBuilders.delete("/camiones/" + camion.getUsuarioId()))
                .andExpect(status().isNoContent());
    }

    @Test
    void camionControllerPatenteObligatoria() throws Exception {
        CamionCreateRequest request = new CamionCreateRequest(
                1L, null, 50.0, 2.5, 1000.0
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.post("/camiones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest())
                .andReturn();

        ErrorResponse error = mapper.readValue(
                result.getResponse().getContentAsString(),
                ErrorResponse.class
        );
        assertEquals("la patente es obligatoria", error.message());
    }
}
