package ar.edu.utn.frba.ddsi.logistica.api;

import ar.edu.utn.frba.ddsi.logistica.dto.filtro.EntregaFiltro;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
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
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.services.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.services.clients.RouteGeneratorClient;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

@SpringBootTest
class EntregaServiceApplicationTests {

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        MongoDePrueba.configurar(registry);
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private EntregaRepository entregaRepository;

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
        // el filtro vacio trae todas las entregas activas
        entregaRepository.findAllByActivoTrue(new EntregaFiltro(null, null, null, null), PageRequest.of(0, Integer.MAX_VALUE))
                .getContent().forEach(entregaRepository::delete);

    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void confirmarRecepcion() throws Exception {
        Camion camion = camionRepository.save(Camion.builder().patente("CAM001").build());

        Entrega entrega = entregaRepository.save(Entrega.builder()
                .deliveryCode("DC-001")
                .camionResponsable(camion)
                .id(0L)
                .direccion("Calle Falsa 123")
                .latitud(-34.0)
                .longitud(-58.0)
                .pesoKg(10.0)
                .volumenM3(0.5)
                .cantidad(2.0)
                .estado(EstadoEntrega.EN_TRASLADO)
                .build());

        ConfirmarEntregaRequest request = new ConfirmarEntregaRequest(EstadoEntrega.ENTREGADA, "una razon", null);

        mockMvc.perform(
                        MockMvcRequestBuilders.post("/entregas/" + entrega.getId() + "/estado")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk());

        Entrega updated = entregaRepository.findById(entrega.getId()).orElseThrow();
        assertEquals(EstadoEntrega.ENTREGADA, updated.getEstado());
    }

    @Test
    void confirmarRecepcionNotFound() throws Exception {
        ConfirmarEntregaRequest request = new ConfirmarEntregaRequest(EstadoEntrega.ENTREGADA, "una razon", null);

        mockMvc.perform(
                        MockMvcRequestBuilders.post("/entregas/999/estado")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isNotFound());
    }
}