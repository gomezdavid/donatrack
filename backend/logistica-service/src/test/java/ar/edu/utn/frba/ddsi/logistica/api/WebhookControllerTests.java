package ar.edu.utn.frba.ddsi.logistica.api;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.PlanificacionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.RutaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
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

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@SpringBootTest
class WebhookControllerTests {

    @DynamicPropertySource
    static void mongo(DynamicPropertyRegistry registry) {
        MongoDePrueba.configurar(registry);
    }

    @Autowired
    private WebApplicationContext context;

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
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void webhookFirmaValida() throws Exception {
        String requestBody = "{\"event_id\":\"evt-001\",\"event_type\":\"routing.completed\",\"request_id\":\"REQ-001\",\"timestamp\":\"2026-07-05T12:00:00Z\",\"data\":{\"routes\":[],\"unassignedDeliveries\":[]}}";

        String clientSecret = "test-client-secret";
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec key = new SecretKeySpec(
                clientSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"
        );
        mac.init(key);
        byte[] hash = mac.doFinal(requestBody.getBytes(StandardCharsets.UTF_8));
        String expected = "sha256=" + HexFormat.of().formatHex(hash);

        mockMvc.perform(
                        MockMvcRequestBuilders.post("/api/webhook")
                                .header("X-Signature", expected)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isOk());
    }

    @Test
    void webhookFirmaInvalida() throws Exception {
        String requestBody = "{\"event_id\":\"evt-001\",\"event_type\":\"routing.completed\",\"request_id\":\"REQ-001\",\"timestamp\":\"2026-07-05T12:00:00Z\",\"data\":{\"routes\":[],\"unassignedDeliveries\":[]}}";

        mockMvc.perform(
                        MockMvcRequestBuilders.post("/api/webhook")
                                .header("X-Signature", "sha256=fake-signature")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestBody)
                )
                .andExpect(status().isUnauthorized());
    }
}
