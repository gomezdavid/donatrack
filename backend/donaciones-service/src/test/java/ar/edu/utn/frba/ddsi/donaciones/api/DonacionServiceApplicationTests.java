package ar.edu.utn.frba.ddsi.donaciones.api;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.*;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoUso;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.SubCategoriasRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;


import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class DonacionServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private DonantesRepository donantesRepository;

    @Autowired
    private CategoriasRepository categoriasRepository;

    @Autowired
    private SubCategoriasRepository subCategoriaRepository;

    @Autowired
    private ObjectMapper mapper;


    // verify(observerAsignacionSubDonacion, times(1)).serNotificadoPorAsignacion(any(SubDonacion.class));
    // verify(observerRecepcionSubDonacion, times(1)).serNotificadoPorRecepcion(any(SubDonacion.class));

    private MockMvc mockMvc;

    private Donante juridico;
    private Donante representante;
    private Donante humano;

    private Categoria categoriaVencimiento;
    private Categoria categoriaUso;

    private SubCategoria subCategoriaVencimiento1;
    private SubCategoria subCategoriaVencimiento2;

    private SubCategoria subCategoriaUso1;
    private SubCategoria subCategoriaUso2;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        SesionDePrueba.comoAdministrador();

        crearDonantes();
        crearCategorias();
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void CrearDonacionBienUsado() throws Exception {

        DonacionRequestCreate request = new DonacionRequestCreate(
                juridico.getId(),
                representante.getId(),
                "Bienes de una empresa",
                List.of(
                        new BienRequestCreate(
                                subCategoriaUso1.getId(),
                                null,
                                "silla oficina viejas",
                                4.0,
                                0.5,
                                0.5,
                                EstadoUso.USADO,
                                null
                        )
                )
        );

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders.post("/donaciones")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andDo(print())
                .andExpect(status().isCreated())
                .andReturn();

        DonacionResponse response =
                mapper.readValue(
                        result.getResponse().getContentAsString(),
                        DonacionResponse.class
                );

        assertEquals(juridico.getId(),      response.donanteId());
        assertEquals(representante.getId(), response.representanteId());
        assertEquals("Bienes de una empresa", response.descripcion());
        assertEquals(1, response.subDonaciones().elementos().size());

        SubDonacionResponse sub = response.subDonaciones().elementos().getFirst();
        assertEquals(response.id(), sub.donacionId());
        assertEquals(4.0, sub.cantidad());
        assertEquals(subCategoriaUso1.getId(), sub.subCategoria().id());
        assertNull(sub.necesidadId());
        assertEquals(EstadoUso.USADO, sub.bienes().elementos().getFirst().estadoUso());
        assertNull(sub.bienes().elementos().getFirst().vencimiento());
        assertEquals(EstadoDonacion.Deposito, sub.estado());
        assertEquals(1, sub.estados().elementos().size());
        assertEquals(EstadoDonacion.Deposito, sub.estados().elementos().getFirst().estado());

    }

    private void crearDonantes() {
        // los usuarios viven en auth: aca solo hace falta un id distinto para cada donante
        Usuario userJur = AuthDePrueba.usuario(Rol.DONANTE);
        Usuario userRep = AuthDePrueba.usuario(Rol.DONANTE);
        Usuario userHum = AuthDePrueba.usuario(Rol.DONANTE);

        juridico = Donante.builder()
                .razonSocial("razon")
                .tipoOrganizacion(TipoOrganizacion.EMPRESA)
                .rubro(Rubro.EDUCACION)
                .representantes(new ArrayList<>())
                .tipoDonante(TipoDonante.JURIDICO)
                .ultimaDonacionRealizada(LocalDate.now().minusDays(5))
                .direccion(new Direccion("direccion", null, null))
                .documento("4567282478")
                .usuario(userJur)
                .build();
        juridico.setId(userJur.getId());

        representante = Donante.builder()
                .nombre("rep")
                .apellido("rep")
                .fechaNacimiento(LocalDate.now().minusYears(24))
                .genero("M")
                .tipoDonante(TipoDonante.HUMANO)
                .ultimaDonacionRealizada(LocalDate.now().minusDays(7))
                .direccion(new Direccion("direccion", null, null))
                .documento("45612543")
                .usuario(userRep)
                .build();
        representante.setId(userRep.getId());

        humano = Donante.builder()
                .nombre("humano")
                .apellido("humano")
                .fechaNacimiento(LocalDate.now().minusYears(20))
                .genero("M")
                .tipoDonante(TipoDonante.HUMANO)
                .ultimaDonacionRealizada(LocalDate.now().minusDays(7))
                .direccion(new Direccion("direccion", null, null))
                .documento("13456789")
                .usuario(userHum)
                .build();
        humano.setId(userHum.getId());

        juridico = donantesRepository.save(juridico);
        juridico.agregarRepresentante(representante);
        representante = donantesRepository.save(representante);
        humano = donantesRepository.save(humano);
    }

    private void crearCategorias() {

        categoriaVencimiento = Categoria.builder().descripcion("vencimiento").atributo(Atributo.VENCIMIENTO).subCategorias(new ArrayList<>()).build();
        categoriaUso         = Categoria.builder().descripcion("uso").atributo(Atributo.USO).subCategorias(new ArrayList<>()).build();

        subCategoriaVencimiento1 = SubCategoria.builder().categoria(categoriaVencimiento).descripcion("vencible1").unidadMinima(Unidad.GR).build();
        subCategoriaVencimiento2 = SubCategoria.builder().categoria(categoriaVencimiento).descripcion("vencible2").unidadMinima(Unidad.GR).build();

        categoriaVencimiento.getSubCategorias().add(subCategoriaVencimiento1);
        categoriaVencimiento.getSubCategorias().add(subCategoriaVencimiento2);

        subCategoriaUso1 = SubCategoria.builder().categoria(categoriaUso).descripcion("usable1").unidadMinima(Unidad.UNIDADES).build();
        subCategoriaUso2 = SubCategoria.builder().categoria(categoriaUso).descripcion("usable2").unidadMinima(Unidad.UNIDADES).build();

        categoriaUso.getSubCategorias().add(subCategoriaUso1);
        categoriaUso.getSubCategorias().add(subCategoriaUso2);

        categoriaVencimiento = categoriasRepository.save(categoriaVencimiento);
        categoriaUso         = categoriasRepository.save(categoriaUso);

        subCategoriaRepository.save(subCategoriaUso1);
        subCategoriaRepository.save(subCategoriaUso2);
        subCategoriaRepository.save(subCategoriaVencimiento1);
        subCategoriaRepository.save(subCategoriaVencimiento2);
    }
}