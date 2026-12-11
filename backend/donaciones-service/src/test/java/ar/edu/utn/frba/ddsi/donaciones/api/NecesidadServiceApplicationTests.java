package ar.edu.utn.frba.ddsi.donaciones.api;

import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.*;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.SubCategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.DonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.PedidosRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.IncentivoClient;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
public class NecesidadServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private BeneficiariosRepository beneficiariosRepository;

    @Autowired
    private CategoriasRepository categoriasRepository;

    @Autowired
    private SubCategoriasRepository subCategoriaRepository;

    @Autowired
    private DonacionesRepository donacionesRepository;

    @Autowired
    private SubDonacionesRepository subDonacionesRepository;

    @Autowired
    private DonantesRepository donantesRepository;

    @Autowired
    private NecesidadesRepository necesidadesRepository;

    @Autowired
    private PedidosRepository pedidosRepository;

    // los usuarios los da auth-service y la asignacion se le avisa a incentivos: los dos se simulan
    @MockitoBean
    private AuthClient authClient;

    @MockitoBean
    private IncentivoClient incentivoClient;

    private MockMvc mockMvc;

    private final ObjectMapper mapper = new ObjectMapper();

    private Beneficiario beneficiario;

    private SubCategoria subCategoria;

    private SubDonacion subDonacion;



    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        SesionDePrueba.comoAdministrador();
        AuthDePrueba.simular(authClient);

        Usuario usuario = AuthDePrueba.usuario(Rol.BENEFICIARIO);

        beneficiario = Beneficiario
                .builder()
                .tipoEntidad(TipoEntidad.COMEDOR)
                .direccion(new Direccion("Direccion", null, null))
                .razonSocial("Beneficiario Test")
                .ultimaDonacionRecibida(LocalDate.now())
                .usuario(usuario)
                .cantActual(0L)
                .cantAnterior(0L)
                .build();
        beneficiario.setId(usuario.getId());

        beneficiariosRepository.save(beneficiario);

        Categoria categoria = Categoria.builder().descripcion("Bienes Usados").atributo(Atributo.USO).subCategorias(new ArrayList<>()).build();
        subCategoria = SubCategoria.builder().categoria(categoria).descripcion("Sillas").unidadMinima(Unidad.UNIDADES).build();

        categoria.getSubCategorias().add(subCategoria);
        categoriasRepository.save(categoria);
        subCategoriaRepository.save(subCategoria);

        Usuario userDon = AuthDePrueba.usuario(Rol.DONANTE);

        Donante donante = Donante
                .builder()
                .nombre("nom")
                .apellido("ape")
                .fechaNacimiento(LocalDate.now().minusYears(20))
                .genero("masc")
                .tipoDonante(TipoDonante.HUMANO)
                .ultimaDonacionRealizada(LocalDate.now().minusMonths(2))
                .direccion(new Direccion("direccion 12", null, null))
                .documento("23456789")
                .usuario(userDon)
                .build();
        donante.setId(userDon.getId());

        Donacion donacion = Donacion.builder()
                .donante(donante)
                .descripcion("prueba")
                .fecha(LocalDate.now())
                .subDonaciones(new ArrayList<>())
                .build();

        subDonacion = SubDonacion.builder()
                .donacion(donacion)
                .subCategoria(subCategoria)
                .cantidad(4.0)
                .bienes(List.of(Bien.builder().cantidad(4.0).build()))
                .estado(EstadoDonacion.Deposito)
                .historial(new ArrayList<>())
                .build();

        donacion.getSubDonaciones().add(subDonacion);

        donantesRepository.save(donante);
        donacionesRepository.save(donacion);
        subDonacionesRepository.save(subDonacion);

    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void CreateNecesidad() throws Exception {

        NecesidadRequestCreate request =new NecesidadRequestCreate(
                beneficiario.getId(),
                "Necesitamos sillas",
                LocalDate.now().plusDays(30),
                List.of(
                        new PedidoRequestCreate(
                                subCategoria.getId(),
                                10.0
                        )
                )
        );

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders
                        .post("/necesidades")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andReturn();

        NecesidadResponse response =
                mapper.readValue(
                        result.getResponse().getContentAsString(),
                        NecesidadResponse.class
                );

        assertNotNull(response.id());
        assertEquals(beneficiario.getId(), response.beneficiario().id());
        assertEquals("Necesitamos sillas", response.descripcion());
        assertEquals(EstadoNecesidad.enProceso, response.estado());
        assertEquals(LocalDate.now(), response.fechaInicio());
        assertEquals(LocalDate.now().plusDays(30), response.fechaFinalizacion());
        assertEquals(1, response.pedidos().elementos().size());
        PedidoResponse pedido = response.pedidos().elementos().getFirst();
        assertEquals(subCategoria.getId(), pedido.subCategoria().id());
        assertEquals(0.0, pedido.actual());
        assertEquals(10.0, pedido.objetivo());
        assertNull(pedido.subDonacionesId());
    }

    @Test
    void AsignarSubdonacion() throws Exception {
        Necesidad necesidad = necesidadesRepository.save(
                Necesidad.builder()
                        .beneficiario(beneficiario)
                        .descripcion("Necesitamos sillas")
                        .fechaInicio(LocalDate.now())
                        .estado(EstadoNecesidad.enProceso)
                        .build()
        );
        Pedido pedido = pedidosRepository.save(
                Pedido.builder()
                        .necesidad(necesidad)
                        .subCategoria(subCategoria)
                        .cantidadObjetivo(10.0)
                        .cantidadActual(0.0)
                        .subDonaciones(new ArrayList<>())
                        .build()
        );

        AsignacionPedidoRequest request = new AsignacionPedidoRequest(beneficiario.getUsuario().getId(), subDonacion.getId());

        MvcResult result = mockMvc.perform(MockMvcRequestBuilders
                        .post("/necesidades/{id}/subdonaciones", pedido.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isOk())
                .andReturn();

        PedidoResponse response = mapper.readValue(
            result.getResponse().getContentAsString(),
            PedidoResponse.class
        );

        assertEquals(pedido.getId(), response.id());
        assertEquals(1, response.subDonacionesId().elementos().size());
        assertEquals(subDonacion.getId(), response.subDonacionesId().elementos().getFirst());
        assertEquals(subCategoria.getId(), response.subCategoria().id());
        assertEquals(4.0, response.actual());

        // la asignacion suma para las misiones del donante
        verify(incentivoClient).NotificarAsignacion(any(SubDonacion.class));
    }
}
