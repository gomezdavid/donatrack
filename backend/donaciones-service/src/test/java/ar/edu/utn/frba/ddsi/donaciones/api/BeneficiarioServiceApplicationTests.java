package ar.edu.utn.frba.ddsi.donaciones.api;

import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.GobArApiCaller;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.BeneficiariosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.TipoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.EventosOutboxRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.outbox.OutboxService;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class BeneficiarioServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private BeneficiariosRepository beneficiariosRepository;

    @Autowired
    private EventosOutboxRepository eventosOutboxRepository;

    @Autowired
    private ObjectMapper mapper;

    private MockMvc mockMvc;

    private Usuario usuario;
    private Beneficiario beneficiario;

    // la api de georef del gobierno es externa: en los tests devuelve siempre la misma direccion
    @MockitoBean
    private GobArApiCaller gobArApiCaller;

    // el usuario de la entidad lo crea auth-service, que en los tests se simula
    @MockitoBean
    private AuthClient authClient;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        SesionDePrueba.comoAdministrador();
        when(gobArApiCaller.getCalle(any())).thenReturn(new DireccionDTO("Mi direccion", -34.0, -58.0));
        AuthDePrueba.simular(authClient);

        usuario = AuthDePrueba.usuario(Rol.BENEFICIARIO);

        beneficiario = Beneficiario.builder()
                .tipoEntidad(TipoEntidad.COMEDOR)
                .direccion(new Direccion("direccion", null, null))
                .razonSocial("beneficiario")
                .usuario(usuario)
                .cantActual(0L)
                .cantAnterior(0L)
                .ultimaDonacionRecibida(LocalDate.now())
                .build();
        beneficiario.setId(usuario.getId());
        beneficiariosRepository.save(beneficiario);
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void CreateBeneficiario() throws Exception {
        long eventos = eventosOutboxRepository.count();
        BeneficiarioRequestCreate request =
                new BeneficiarioRequestCreate(
                        TipoEntidad.COMEDOR,
                        "Comedor Los Pibes",
                        "+1122334455",
                        "comedor@test.com",
                        new DireccionRequest("Buenos Aires", "Corrientes 200", 58L),
                        new UsuarioRequest("nuevoUsuario@test.com", "password"),
                        null
                );

        MvcResult result = mockMvc
                .perform(
                        post("/beneficiarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andReturn();

        BeneficiarioResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                BeneficiarioResponse.class
        );

        assertEquals(TipoEntidad.COMEDOR, response.tipoEntidad());
        assertEquals("Comedor Los Pibes", response.razon());
        // queda guardada la direccion normalizada que devuelve georef (en el test, la simulada)
        assertEquals("Mi direccion", response.direccion().direccion());

        // el usuario lo crea auth con rol de entidad y la entidad queda con su mismo id
        verify(authClient).crearUsuario(new UsuarioRequest("nuevoUsuario@test.com", "password"), Rol.BENEFICIARIO, List.of());
        assertEquals("nuevoUsuario@test.com", response.usuario().username());
        assertEquals(response.usuario().id(), response.id());
        assertTrue(beneficiariosRepository.findById(response.id()).isPresent());

        // el alta del destinatario queda en el outbox en la misma transaccion que la entidad
        List<EventoOutbox> nuevos = eventosOutboxRepository.findAll(Sort.by("id")).stream().skip(eventos).toList();
        assertEquals(1, nuevos.size());
        assertEquals(TipoEventoOutbox.DESTINATARIO_REGISTRADO, nuevos.getFirst().getTipo());
        assertEquals(OutboxService.agregado(response.id()), nuevos.getFirst().getAgregado());
    }

    // el username repetido lo rechaza auth (ver UsuarioServiceApplicationTests en auth-service):
    // aca se prueba que el alta se corte sin guardar la entidad ni avisar a notificaciones
    @Test
    void CreateBeneficiarioUsernameDuplicado() throws Exception {
        doThrow(new BusinessException("El usuario ya existe"))
                .when(authClient).crearUsuario(eq(new UsuarioRequest("usuario", "password")), any(), any());
        long entidades = beneficiariosRepository.count();
        long eventos = eventosOutboxRepository.count();

        BeneficiarioRequestCreate request =
                new BeneficiarioRequestCreate(
                        TipoEntidad.COMEDOR,
                        "Comedor",
                        "+1122334455",
                        "comedor@test.com",
                        new DireccionRequest("Buenos Aires", "Corrientes 200", 58L),
                        new UsuarioRequest("usuario", "password"),
                        null
                );

        mockMvc.perform(
                post("/beneficiarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isBadRequest());

        assertEquals(entidades, beneficiariosRepository.count());
        assertEquals(eventos, eventosOutboxRepository.count());
    }
}
