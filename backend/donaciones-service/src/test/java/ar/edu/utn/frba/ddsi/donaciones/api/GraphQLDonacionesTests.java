package ar.edu.utn.frba.ddsi.donaciones.api;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoUso;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.BeneficiariosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.DonantesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.CategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.SubCategoriasRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.DonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.NecesidadesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.PedidosRepository;
import jakarta.persistence.EntityManagerFactory;
import jakarta.servlet.Filter;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.HttpGraphQlTester;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.client.MockMvcWebTestClient;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

// prueba /graphql de punta a punta: filtro de JWT real, controllers graphql y consultas a H2.
// Las estadisticas de hibernate cuentan los selects, para comprobar que pedir menos campos
// hace menos consultas y que los campos anidados se cargan en lote (sin N+1)
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:donaciones_graphql;DB_CLOSE_DELAY=-1;MODE=MySQL",
        "spring.jpa.properties.hibernate.generate_statistics=true"
})
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class GraphQLDonacionesTests {

    private static final long ANA = 9001L;
    private static final long BETO = 9002L;
    private static final long COMEDOR = 9101L;
    private static final long ADMIN = 1L;
    private static final long CHOFER = 7L;

    @Autowired private WebApplicationContext context;
    @Autowired private JwtUtil jwtUtil;
    @Autowired private EntityManagerFactory entityManagerFactory;
    @Autowired private CategoriasRepository categoriasRepository;
    @Autowired private SubCategoriasRepository subCategoriasRepository;
    @Autowired private DonantesRepository donantesRepository;
    @Autowired private BeneficiariosRepository beneficiariosRepository;
    @Autowired private NecesidadesRepository necesidadesRepository;
    @Autowired private PedidosRepository pedidosRepository;
    @Autowired private DonacionesRepository donacionesRepository;
    @Autowired private SubDonacionesRepository subDonacionesRepository;

    private Long enDepositoAna;
    private Long asignadaAna;
    private Long enDepositoBeto;
    private Long necesidadComedor;

    @BeforeAll
    void cargarDatos() {
        Categoria abrigo = categoriasRepository.save(Categoria.builder()
                .descripcion("Abrigo gql").atributo(Atributo.USO).build());
        SubCategoria camperas = subCategoriasRepository.save(SubCategoria.builder()
                .categoria(abrigo).descripcion("Camperas gql").unidadMinima(Unidad.UNIDADES).build());

        Donante ana = donante(ANA, "Ana", "Gomez");
        Donante beto = donante(BETO, "Beto", "Ruiz");

        Beneficiario comedor = Beneficiario.builder()
                .razonSocial("Comedor Los Pibes").tipoEntidad(TipoEntidad.COMEDOR).cantActual(0L).build();
        comedor.setId(COMEDOR);
        comedor = beneficiariosRepository.save(comedor);

        Necesidad necesidad = necesidadesRepository.save(Necesidad.builder()
                .beneficiario(comedor).descripcion("Abrigo para el invierno gql")
                .estado(EstadoNecesidad.enProceso).fechaInicio(LocalDate.now()).build());
        necesidadComedor = necesidad.getId();
        Pedido pedido = pedidosRepository.save(Pedido.builder()
                .necesidad(necesidad).subCategoria(camperas)
                .cantidadObjetivo(10.0).cantidadActual(2.0).build());

        Donacion donacionAna = donacionesRepository.save(Donacion.builder()
                .donante(ana).fecha(LocalDate.now()).descripcion("Ropa de abrigo de Ana").build());
        Donacion donacionBeto = donacionesRepository.save(Donacion.builder()
                .donante(beto).fecha(LocalDate.now()).descripcion("Campera de Beto").build());

        enDepositoAna = subDonacion(donacionAna, camperas, EstadoDonacion.Deposito, null, "Campera azul", "Campera roja");
        asignadaAna = subDonacion(donacionAna, camperas, EstadoDonacion.Asignado, pedido, "Campera verde");
        enDepositoBeto = subDonacion(donacionBeto, camperas, EstadoDonacion.Deposito, null, "Campera negra");
    }

    @Test
    void soloLosCamposPedidosHacenUnUnicoSelect() {
        Statistics estadisticas = estadisticas();

        como(Rol.ADMINISTRADOR, ADMIN)
                .document("""
                        query($filtro: SubDonacionGraphQLFilter) {
                          subdonaciones(filtro: $filtro) { elementos { id estado } }
                        }
                        """)
                .variable("filtro", Map.of("estados", List.of("Deposito"), "texto", "camperas GQL"))
                .execute()
                .path("subdonaciones.elementos[*].id").entityList(Long.class).containsExactly(enDepositoBeto, enDepositoAna)
                .path("subdonaciones.elementos[0].estado").entity(String.class).isEqualTo("Deposito")
                .path("subdonaciones.elementos[0].subCategoria").pathDoesNotExist()
                .path("subdonaciones.totalPag").pathDoesNotExist();

        // ni count, ni subcategoria, ni bienes: solo la pagina
        assertEquals(1, estadisticas.getPrepareStatementCount());
    }

    @Test
    void losCamposAnidadosSeCarganEnLoteSinNMasUno() {
        Statistics estadisticas = estadisticas();

        como(Rol.ADMINISTRADOR, ADMIN)
                .document("""
                        {
                          subdonaciones(filtro: { texto: "gql" }, tamano: 50) {
                            totalElementos
                            elementos {
                              id
                              donanteNombre
                              subCategoria { descripcion categoria { descripcion } }
                              bienes { descripcion estadoUso }
                            }
                          }
                        }
                        """)
                .execute()
                .path("subdonaciones.totalElementos").entity(Integer.class).isEqualTo(3)
                .path("subdonaciones.elementos[2].donanteNombre").entity(String.class).isEqualTo("Ana Gomez")
                .path("subdonaciones.elementos[2].bienes[*].descripcion").entityList(String.class)
                .containsExactly("Campera azul", "Campera roja")
                .path("subdonaciones.elementos[0].subCategoria.categoria.descripcion").entity(String.class).isEqualTo("Abrigo gql");

        // pagina + count + un select por cada campo anidado (donantes, subcategorias, bienes),
        // sin importar cuantas filas tenga la pagina
        assertEquals(5, estadisticas.getPrepareStatementCount());
    }

    @Test
    void elDonanteSoloVeSusSubdonaciones() {
        como(Rol.DONANTE, ANA)
                .document("{ subdonaciones { elementos { id donanteId } } }")
                .execute()
                .path("subdonaciones.elementos[*].id").entityList(Long.class).containsExactly(asignadaAna, enDepositoAna);
    }

    @Test
    void elDonanteNoPuedePedirLasDeOtro() {
        como(Rol.DONANTE, ANA)
                .document("{ subdonaciones(filtro: { donanteId: " + BETO + " }) { elementos { id } } }")
                .execute()
                .errors()
                .expect(error -> error.getErrorType() == ErrorType.FORBIDDEN)
                .verify();
    }

    @Test
    void elConductorNoVeDonaciones() {
        como(Rol.CONDUCTOR, CHOFER)
                .document("{ subdonacion(id: " + enDepositoAna + ") { id } }")
                .execute()
                .errors()
                .expect(error -> error.getErrorType() == ErrorType.FORBIDDEN)
                .verify();
    }

    @Test
    void laEntidadVeSuNecesidadConPedidosYLoQueRecibio() {
        como(Rol.BENEFICIARIO, COMEDOR)
                .document("""
                        {
                          necesidades {
                            elementos {
                              descripcion
                              beneficiario { razonSocial }
                              pedidos {
                                cantidadObjetivo
                                cumplido
                                subCategoria { descripcion }
                                subDonaciones { id donanteNombre beneficiarioNombre }
                              }
                            }
                          }
                        }
                        """)
                .execute()
                .path("necesidades.elementos[*].descripcion").entityList(String.class).containsExactly("Abrigo para el invierno gql")
                .path("necesidades.elementos[0].beneficiario.razonSocial").entity(String.class).isEqualTo("Comedor Los Pibes")
                .path("necesidades.elementos[0].pedidos[0].cumplido").entity(Boolean.class).isEqualTo(false)
                .path("necesidades.elementos[0].pedidos[0].subDonaciones[*].id").entityList(Long.class).containsExactly(asignadaAna)
                .path("necesidades.elementos[0].pedidos[0].subDonaciones[0].beneficiarioNombre").entity(String.class).isEqualTo("Comedor Los Pibes");
    }

    @Test
    void unDonanteQueMiraUnaNecesidadNoVeLoQueDonaronOtros() {
        String consulta = "{ necesidad(id: " + necesidadComedor + ") { pedidos { subDonaciones { id } } } }";

        como(Rol.DONANTE, ANA).document(consulta).execute()
                .path("necesidad.pedidos[0].subDonaciones[*].id").entityList(Long.class).containsExactly(asignadaAna);

        como(Rol.DONANTE, BETO).document(consulta).execute()
                .path("necesidad.pedidos[0].subDonaciones").entityList(Object.class).hasSize(0);
    }

    @Test
    void adminFiltraDonacionesPorEstadoDeSusSubdonaciones() {
        como(Rol.ADMINISTRADOR, ADMIN)
                .document("""
                        query($desde: Fecha) {
                          donaciones(filtro: { estadoSubDonacion: Asignado, fechaDesde: $desde }) {
                            totalPag
                            elementos { descripcion donante { nombre tipo } subDonaciones { estado } }
                          }
                        }
                        """)
                .variable("desde", LocalDate.now().minusDays(1).toString())
                .execute()
                .path("donaciones.totalPag").entity(Integer.class).isEqualTo(1)
                .path("donaciones.elementos[*].descripcion").entityList(String.class).containsExactly("Ropa de abrigo de Ana")
                .path("donaciones.elementos[0].donante.nombre").entity(String.class).isEqualTo("Ana Gomez")
                .path("donaciones.elementos[0].subDonaciones[*].estado").entityList(String.class)
                .containsExactly("Asignado", "Deposito");
    }

    @Test
    void unTamanoDePaginaFueraDeRangoEsBadRequest() {
        como(Rol.ADMINISTRADOR, ADMIN)
                .document("{ subdonaciones(tamano: 500) { elementos { id } } }")
                .execute()
                .errors()
                .expect(error -> error.getErrorType() == ErrorType.BAD_REQUEST)
                .verify();
    }

    /* ── utils ─────────────────────────────────────────────── */

    // cada consulta pasa por el filtro de seguridad real con un JWT firmado como lo haria auth-service
    private HttpGraphQlTester como(Rol rol, long usuarioId) {
        String token = jwtUtil.generarAccessToken(usuarioId, "usuario" + usuarioId, List.of(), rol);
        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(context.getBean("springSecurityFilterChain", Filter.class))
                .build();
        WebTestClient cliente = MockMvcWebTestClient.bindTo(mockMvc)
                .baseUrl("/graphql")
                .defaultHeader("Authorization", "Bearer " + token)
                .build();
        return HttpGraphQlTester.create(cliente);
    }

    private Statistics estadisticas() {
        Statistics estadisticas = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        estadisticas.clear();
        return estadisticas;
    }

    private Donante donante(long id, String nombre, String apellido) {
        Donante donante = Donante.builder().nombre(nombre).apellido(apellido).tipoDonante(TipoDonante.HUMANO).build();
        donante.setId(id);
        return donantesRepository.save(donante);
    }

    private Long subDonacion(Donacion donacion, SubCategoria subCategoria, EstadoDonacion estado, Pedido pedido, String... bienes) {
        SubDonacion sub = SubDonacion.builder()
                .donacion(donacion).subCategoria(subCategoria).estado(estado).pedido(pedido)
                .cantidad((double) bienes.length).pesoKg(1.0).volumenM3(0.1)
                .bienes(new ArrayList<>()).historial(new ArrayList<>())
                .build();
        for (String descripcion : bienes)
            sub.getBienes().add(Bien.builder()
                    .descripcion(descripcion).cantidad(1.0).pesoKg(1.0).volumenM3(0.1)
                    .estado(EstadoUso.NUEVO).subDonacion(sub).build());
        return subDonacionesRepository.save(sub).getId();
    }
}
