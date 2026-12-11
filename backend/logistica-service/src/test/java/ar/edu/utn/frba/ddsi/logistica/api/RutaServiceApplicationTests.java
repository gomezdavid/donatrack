package ar.edu.utn.frba.ddsi.logistica.api;

import dev.morphia.DeleteOptions;
import dev.morphia.Datastore;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.RutaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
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

import java.time.LocalDateTime;
import java.util.List;

@SpringBootTest
class RutaServiceApplicationTests {

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        MongoDePrueba.configurar(registry);
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private RutaRepository rutaRepository;

    @Autowired
    private EntregaRepository entregaRepository;

    @Autowired
    private CamionRepository camionRepository;

    @Autowired
    private Datastore datastore;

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
        // se borran directo en mongo, sin cargarlas: una ruta vieja puede apuntar a un camion
        // que ya borraron los tests de camiones, y al leerla falla la referencia
        datastore.find(Ruta.class).delete(new DeleteOptions().multi(true));
        datastore.find(Entrega.class).delete(new DeleteOptions().multi(true));
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void findAllRutas() throws Exception {
        Camion camion = Camion.builder()
                .patente("ABC123")
                .capacidadDeVolumen(50.0)
                .altura(2.5)
                .capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE)
                .build();
        // la ruta referencia al camion (@Reference): tiene que estar guardado antes
        Ruta ruta = Ruta.builder()
                .assignedRouteId("R-001")
                .camion(camionRepository.save(camion))
                .estado(EstadoRuta.PLANIFICA)
                .horarioEstimadoInicio(LocalDateTime.now())
                .horarioEstimadoFin(LocalDateTime.now().plusHours(2))
                .distanciaTotalKm(100.0)
                .duracionTotalMins(120)
                .destinos(List.of())
                .build();
        rutaRepository.save(ruta);

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.get("/rutas"))
                .andExpect(status().isOk())
                .andReturn();

        String json = result.getResponse().getContentAsString();
        assertTrue(json.contains("R-001"));
    }

    @Test
    void findRutaById() throws Exception {
        Camion camion = Camion.builder()
                .patente("DEF456")
                .capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE)
                .build();
        Ruta ruta = rutaRepository.save(Ruta.builder()
                .assignedRouteId("R-002")
                .camion(camionRepository.save(camion))
                .estado(EstadoRuta.PLANIFICA)
                .horarioEstimadoInicio(LocalDateTime.now())
                .horarioEstimadoFin(LocalDateTime.now().plusHours(2))
                .destinos(List.of())
                .build());

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.get("/rutas/" + ruta.getId()))
                .andExpect(status().isOk())
                .andReturn();

        assertTrue(result.getResponse().getContentAsString().contains("R-002"));
    }

    @Test
    void findRutaByIdNotFound() throws Exception {
        mockMvc.perform(
                        MockMvcRequestBuilders.get("/rutas/999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void iniciarRecorrido() throws Exception {
        Entrega e1 = entregaRepository.save(Entrega.builder()
                .deliveryCode("DC-001")
                .estado(EstadoEntrega.ASIGNADA)
                .build());
        Entrega e2 = entregaRepository.save(Entrega.builder()
                .deliveryCode("DC-002")
                .estado(EstadoEntrega.ASIGNADA)
                .build());

        Camion camion = Camion.builder()
                .patente("ABC123")
                .capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE)
                .build();

        Destino d1 = new Destino(1, LocalDateTime.now(), e1);
        Destino d2 = new Destino(2, LocalDateTime.now(), e2);

        Ruta ruta = rutaRepository.save(Ruta.builder()
                .assignedRouteId("R-003")
                .camion(camionRepository.save(camion))
                .estado(EstadoRuta.PLANIFICA)
                .horarioEstimadoInicio(LocalDateTime.now())
                .horarioEstimadoFin(LocalDateTime.now().plusHours(2))
                .destinos(List.of(d1, d2))
                .build());

        mockMvc.perform(
                        MockMvcRequestBuilders.post("/rutas/" + ruta.getId() + "/iniciar"))
                .andExpect(status().isOk());

        Ruta updated = rutaRepository.findByIdAndActivoTrue(ruta.getId()).orElseThrow();
        assertEquals(EstadoRuta.EN_CURSO, updated.getEstado());
        assertEquals(EstadoEntrega.EN_TRASLADO, entregaRepository.findByDeliveryCodeAndActivoTrue(e1.getDeliveryCode()).orElseThrow().getEstado());
    }

    @Test
    void iniciarRecorridoEstadoIncorrecto() throws Exception {
        Camion camion = Camion.builder()
                .patente("GHI789")
                .capacidadDeVolumen(50.0).altura(2.5).capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE)
                .build();
        Ruta ruta = rutaRepository.save(Ruta.builder()
                .assignedRouteId("R-004")
                .camion(camionRepository.save(camion))
                .estado(EstadoRuta.EN_CURSO)
                .horarioEstimadoInicio(LocalDateTime.now())
                .horarioEstimadoFin(LocalDateTime.now().plusHours(2))
                .destinos(List.of())
                .build());

        mockMvc.perform(
                        MockMvcRequestBuilders.post("/rutas/" + ruta.getId() + "/iniciar"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void iniciarRecorridoNotFound() throws Exception {
        mockMvc.perform(
                        MockMvcRequestBuilders.post("/rutas/999/iniciar"))
                .andExpect(status().isNotFound());
    }
}
