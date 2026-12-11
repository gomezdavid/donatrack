package ar.edu.utn.frba.ddsi.donaciones.api;

import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.GobArApiCaller;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.RepresentanteRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.IncentivoClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.verify;

@SpringBootTest
public class DonanteServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DonantesRepository donantesRepository;

    private MockMvc mockMvc;

    private final ObjectMapper mapper = new ObjectMapper();

    private Donante humano;
    private Donante juridico;

    // la api de georef del gobierno es externa: en los tests devuelve siempre la misma direccion
    @MockitoBean
    private GobArApiCaller gobArApiCaller;

    // el usuario lo crea auth-service y el alta se le avisa a incentivos: los dos se simulan
    @MockitoBean
    private AuthClient authClient;

    @MockitoBean
    private IncentivoClient incentivoClient;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        SesionDePrueba.comoAdministrador();
        when(gobArApiCaller.getCalle(any())).thenReturn(new DireccionDTO("Mi direccion", -34.0, -58.0));
        AuthDePrueba.simular(authClient);

        Usuario usuario = AuthDePrueba.usuario(Rol.DONANTE);
        Usuario usuario2 = AuthDePrueba.usuario(Rol.DONANTE);

        humano = Donante.builder()
                .nombre("Juan")
                .apellido("Perez")
                .fechaNacimiento(LocalDate.of(2000,1,1))
                .genero("M")
                .tipoDonante(TipoDonante.HUMANO)
                .direccion(new Direccion("Dir", null, null))
                .documento("123")
                .usuario(usuario)
                .build();
        humano.setId(usuario.getId());

        juridico = Donante.builder()
                .razonSocial("Empresa SA")
                .tipoOrganizacion(TipoOrganizacion.EMPRESA)
                .rubro(Rubro.EDUCACION)
                .representantes(new ArrayList<>())
                .tipoDonante(TipoDonante.JURIDICO)
                .direccion(new Direccion("Dir", null, null))
                .documento("456")
                .usuario(usuario2)
                .build();
        juridico.setId(usuario2.getId());

        donantesRepository.save(humano);
        donantesRepository.save(juridico);
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void CrearDonanteJuridico() throws Exception {

        DonanteRequestCreate request = new DonanteRequestCreate(
                null,
                null,
                null,
                null,
                "empresa alimento",
                TipoOrganizacion.EMPRESA,
                Rubro.ALIMENTO,
                TipoDonante.JURIDICO,
                "mail@mail.com",
                new DireccionRequest("Ciudad Autónoma de Buenos Aires", "Medrano", 951L),
                "12345678",
                new UsuarioRequest("juridico@mail.com", "pass"),
                false
        );

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders
                        .post("/donantes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isCreated())
                .andReturn();

        DonanteResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                DonanteResponse.class
        );

        assertNotNull(response.id());

        assertNull(response.nombre());
        assertNull(response.apellido());
        assertNull(response.fechaNacimiento());
        assertNull(response.genero());

        assertEquals("empresa alimento", response.razonSocial());
        assertEquals(TipoOrganizacion.EMPRESA, response.tipoOrganizacion());
        assertEquals(Rubro.ALIMENTO, response.rubro());
        assertTrue(response.representantes().isEmpty());
        assertEquals("Mi direccion", response.direccion().direccion());
        assertEquals(TipoDonante.JURIDICO, response.tipoDonante());
        assertEquals("12345678", response.documento());

        // el usuario lo crea auth y el donante queda con su mismo id
        verify(authClient).crearUsuario(new UsuarioRequest("juridico@mail.com", "pass"), Rol.DONANTE, List.of());
        assertEquals("juridico@mail.com", response.usuario().username());
        assertEquals(response.usuario().id(), response.id());
        assertTrue(donantesRepository.findByIdAndActivoTrue(response.id()).isPresent());
    }

    @Test
    void CrearDonanteHumano() throws Exception {
        DonanteRequestCreate request = new DonanteRequestCreate(
                "Carlos",
                "Lopez",
                LocalDate.of(1998, 5, 10),
                "M",
                null,
                null,
                null,
                TipoDonante.HUMANO,
                "mail123@mail.com",
                new DireccionRequest("Ciudad Autónoma de Buenos Aires", "Medrano", 951L),
                "12345678",
                new UsuarioRequest("userHumano@mail.com", "password123"),
                false
        );

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders
                        .post("/donantes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isCreated())
                .andReturn();

        DonanteResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                DonanteResponse.class
        );

        assertNotNull(response.id());

        assertEquals("Carlos", response.nombre());
        assertEquals("Lopez", response.apellido());
        assertEquals(LocalDate.of(1998, 5, 10), response.fechaNacimiento());
        assertEquals("M", response.genero());
        assertNull(response.razonSocial());
        assertNull(response.tipoOrganizacion());
        assertNull(response.rubro());
        assertNull(response.representantes());
        assertEquals("Mi direccion", response.direccion().direccion());
        assertEquals(TipoDonante.HUMANO, response.tipoDonante());
        assertEquals("12345678", response.documento());

        verify(authClient).crearUsuario(new UsuarioRequest("userHumano@mail.com", "password123"), Rol.DONANTE, List.of());
        assertEquals("userHumano@mail.com", response.usuario().username());
        assertEquals(response.usuario().id(), response.id());
    }

    @Test
    void agregar_representante() throws Exception {

        RepresentanteRequest request = new RepresentanteRequest(humano.getId());
        MvcResult result = mockMvc.perform(MockMvcRequestBuilders
                .post("/donantes/{id}/representantes", juridico.getId())
                .contentType(MediaType.APPLICATION_JSON)
                .content(mapper.writeValueAsString(request))
        )
        .andExpect(status().isOk())
        .andReturn();

        DonanteResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                DonanteResponse.class
        );

        assertNotNull(response);
        assertEquals(1, response.representantes().size());
        assertEquals(humano.getId(), response.representantes().getFirst());
    }

}
