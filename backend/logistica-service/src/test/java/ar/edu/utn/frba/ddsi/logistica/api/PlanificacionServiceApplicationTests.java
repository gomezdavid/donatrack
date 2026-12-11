package ar.edu.utn.frba.ddsi.logistica.api;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.logistica.dto.callback.CallbackDataDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.callback.CallbackPlanificacionDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.callback.CallbackErrorDTO;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.PlanificacionRuta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.PlanificacionRepository;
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

import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.services.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.services.clients.RouteGeneratorClient;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@SpringBootTest
class PlanificacionServiceApplicationTests {

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        MongoDePrueba.configurar(registry);
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private PlanificacionRepository planificacionRepository;

    @Autowired
    private CamionRepository camionRepository;

    @Autowired
    private EntregaRepository entregaRepository;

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
        var all = planificacionRepository.findAllByActivoTrue(PageRequest.of(0, Integer.MAX_VALUE)).getContent();
        List.copyOf(all).forEach(p -> planificacionRepository.delete(p));
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void consultarEstado() throws Exception {
        PlanificacionRuta planificacion = planificacionRepository.save(
                new PlanificacionRuta("REQ-001", List.of("DC-001", "DC-002"))
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.get("/planificacion/" + planificacion.getId()))
                .andExpect(status().isOk())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        assertTrue(json.contains("REQ-001"));
        assertTrue(json.contains("DC-001"));
    }

    @Test
    void consultarEstadoNotFound() throws Exception {
        mockMvc.perform(
                        MockMvcRequestBuilders.get("/planificacion/999"))
                .andExpect(status().isNotFound());
    }
}
