package ar.edu.utn.frba.ddsi.logistica.api;

import ar.edu.utn.frba.ddsi.commons.auth.dto.UserAuthDTO;
import ar.edu.utn.frba.ddsi.logistica.controllers.graphql.LogisticaGraphQLController;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.CamionNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.ParadaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaNodo;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.ConsultasGraphQLRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.graphql.test.autoconfigure.GraphQlTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.graphql.ExecutionGraphQlService;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.graphql.test.tester.WebGraphQlTester;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// graphql de logistica sin mongo: el repositorio es un mock, asi se ve exactamente que consultas
// dispara cada pedido. Se ejecuta por el WebGraphQlHandler porque es ahi donde spring graphql
// toma el usuario logueado del hilo y lo pasa a los controllers (igual que con el filtro de JWT)
@GraphQlTest(controllers = LogisticaGraphQLController.class)
@Import(LogisticaGraphQLTests.SeguridadDeMetodos.class)
class LogisticaGraphQLTests {

    // el slice no levanta SecurityConfig: sin esto los @PreAuthorize no se evaluan
    @TestConfiguration
    @EnableMethodSecurity
    static class SeguridadDeMetodos {
    }

    @Autowired
    private ExecutionGraphQlService servicio;

    @MockitoBean
    private ConsultasGraphQLRepository consultas;

    @MockitoBean
    private CamionRepository camionRepository;

    private GraphQlTester graphQl;

    @BeforeEach
    void armarTester() {
        graphQl = WebGraphQlTester.create(WebGraphQlHandler.builder(servicio).build());
    }

    @AfterEach
    void limpiarUsuario() {
        SecurityContextHolder.clearContext();
    }

    private void como(String rol, Long usuarioId) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                new UserAuthDTO(usuarioId, rol.toLowerCase()), null,
                List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
    }

    /* ── seleccion de campos ───────────────────────────────── */

    @Test
    void siNoSePideElTotalNiElCamionNoSeConsultan() {
        como("ADMINISTRADOR", 1L);
        when(consultas.buscarEntregas(any(), eq(0), eq(10))).thenReturn(List.of(entrega(3L, 15L), entrega(2L, 15L)));

        graphQl.document("""
                        query { entregas(filtro: {estados: [PENDIENTE]}) { elementos { id estado } numeroPag } }
                        """)
                .execute()
                .path("entregas.elementos[*].id").entityList(String.class).containsExactly("3", "2")
                .path("entregas.numeroPag").entity(Integer.class).isEqualTo(0);

        ArgumentCaptor<EntregaGraphQLFilter> filtro = ArgumentCaptor.forClass(EntregaGraphQLFilter.class);
        verify(consultas).buscarEntregas(filtro.capture(), eq(0), eq(10));
        assertEquals(List.of(EstadoEntrega.PENDIENTE), filtro.getValue().estados());
        verify(consultas, never()).contarEntregas(any());
        verify(consultas, never()).camionesDeEntregas(anyCollection());
        verify(consultas, never()).camionesPorId(anyCollection());
    }

    @Test
    void elCamionDeTodaLaPaginaSeBuscaUnaSolaVez() {
        como("ADMINISTRADOR", 1L);
        when(consultas.buscarEntregas(any(), anyInt(), anyInt()))
                .thenReturn(List.of(entrega(3L, 15L), entrega(2L, 15L), entrega(1L, 16L)));
        when(consultas.contarEntregas(any())).thenReturn(3L);
        when(consultas.camionesDeEntregas(anyCollection())).thenReturn(Map.of(3L, 7L, 2L, 7L, 1L, 8L));
        when(consultas.camionesPorId(anyCollection())).thenReturn(List.of(camion(7L, "AA123BB"), camion(8L, "AC456DD")));

        graphQl.document("""
                        query { entregas { totalElementos elementos { id camion { patente } } } }
                        """)
                .execute()
                .path("entregas.totalElementos").entity(Integer.class).isEqualTo(3)
                .path("entregas.elementos[*].camion.patente").entityList(String.class)
                .containsExactly("AA123BB", "AA123BB", "AC456DD");

        verify(consultas, times(1)).camionesDeEntregas(Set.of(1L, 2L, 3L));
        verify(consultas, times(1)).camionesPorId(Set.of(7L, 8L));
    }

    @Test
    void lasParadasYSusEntregasSeCarganEnLote() {
        como("ADMINISTRADOR", 1L);
        when(consultas.buscarRutas(any(), anyInt(), anyInt())).thenReturn(List.of(ruta(20L), ruta(21L)));
        when(consultas.paradasDeRutas(anyCollection())).thenReturn(Map.of(
                20L, List.of(new ParadaNodo(20L, 1, null, 3L), new ParadaNodo(20L, 2, null, 2L)),
                21L, List.of(new ParadaNodo(21L, 1, null, 1L))));
        when(consultas.entregasPorId(anyCollection())).thenReturn(List.of(entrega(1L, 16L), entrega(2L, 15L), entrega(3L, 15L)));

        graphQl.document("""
                        query { rutas { elementos { id paradas { orden entrega { direccion } } } } }
                        """)
                .execute()
                .path("rutas.elementos[0].paradas[*].entrega.direccion").entityList(String.class)
                .containsExactly("Calle 3", "Calle 2")
                .path("rutas.elementos[1].paradas[0].entrega.direccion").entity(String.class).isEqualTo("Calle 1");

        verify(consultas, times(1)).paradasDeRutas(Set.of(20L, 21L));
        verify(consultas, times(1)).entregasPorId(Set.of(1L, 2L, 3L));
        verify(consultas, never()).camionesDeRutas(anyCollection());
    }

    /* ── alcance por rol ───────────────────────────────────── */

    @Test
    void elChoferSoloVeLasEntregasDeSuCamion() {
        como("CONDUCTOR", 50L);
        when(camionRepository.findByUsuarioIdAndActivoTrue(50L)).thenReturn(Optional.of(camionEntidad(7L)));
        when(consultas.buscarEntregas(any(), anyInt(), anyInt())).thenReturn(List.of(entrega(3L, 15L)));

        graphQl.document("query { entregas { elementos { id } } }")
                .execute()
                .path("entregas.elementos[*].id").entityList(String.class).containsExactly("3");

        ArgumentCaptor<EntregaGraphQLFilter> filtro = ArgumentCaptor.forClass(EntregaGraphQLFilter.class);
        verify(consultas).buscarEntregas(filtro.capture(), anyInt(), anyInt());
        assertEquals(7L, filtro.getValue().camionId());
    }

    @Test
    void elChoferNoPuedePedirLasEntregasDeOtroCamion() {
        como("CONDUCTOR", 50L);
        when(camionRepository.findByUsuarioIdAndActivoTrue(50L)).thenReturn(Optional.of(camionEntidad(7L)));

        graphQl.document("query { entregas(filtro: {camionId: 8}) { elementos { id } } }")
                .execute()
                .errors()
                .satisfy(errores -> assertEquals(ErrorType.FORBIDDEN, errores.getFirst().getErrorType()));

        verify(consultas, never()).buscarEntregas(any(), anyInt(), anyInt());
    }

    @Test
    void elChoferSinCamionNoVeEntregas() {
        como("CONDUCTOR", 51L);
        when(camionRepository.findByUsuarioIdAndActivoTrue(51L)).thenReturn(Optional.empty());

        graphQl.document("query { entregas { elementos { id } totalElementos } }")
                .execute()
                .path("entregas.elementos").entityList(Object.class).hasSize(0)
                .path("entregas.totalElementos").entity(Integer.class).isEqualTo(0);

        verify(consultas, never()).buscarEntregas(any(), anyInt(), anyInt());
    }

    @Test
    void elDonanteVeLasEntregasDeSusDonacionesPeroNoLasRutas() {
        como("DONANTE", 9001L);
        when(consultas.buscarEntregas(any(), anyInt(), anyInt())).thenReturn(List.of());

        graphQl.document("query { entregas { elementos { id } } }")
                .execute()
                .path("entregas.elementos").entityList(Object.class).hasSize(0);
        ArgumentCaptor<EntregaGraphQLFilter> filtro = ArgumentCaptor.forClass(EntregaGraphQLFilter.class);
        verify(consultas).buscarEntregas(filtro.capture(), anyInt(), anyInt());
        assertEquals(9001L, filtro.getValue().donanteId());

        graphQl.document("query { rutas { elementos { id } } }")
                .execute()
                .errors()
                .satisfy(errores -> assertEquals(ErrorType.FORBIDDEN, errores.getFirst().getErrorType()));
        verify(consultas, never()).buscarRutas(any(), anyInt(), anyInt());
    }

    @Test
    void elDonanteNoPuedePedirEntregasDeOtroDonante() {
        como("DONANTE", 9001L);

        graphQl.document("query { entrega(id: 3) { id } }")
                .execute()
                .path("entrega").valueIsNull();

        graphQl.document("query { entregas(filtro: {donanteId: 9002}) { elementos { id } } }")
                .execute()
                .errors()
                .satisfy(errores -> assertEquals(ErrorType.FORBIDDEN, errores.getFirst().getErrorType()));
    }

    @Test
    void unTamanoDePaginaFueraDeRangoEsBadRequest() {
        como("ADMINISTRADOR", 1L);

        graphQl.document("query { entregas(tamano: 500) { elementos { id } } }")
                .execute()
                .errors()
                .satisfy(errores -> assertEquals(ErrorType.BAD_REQUEST, errores.getFirst().getErrorType()));
    }

    /* ── datos ─────────────────────────────────────────────── */

    private static EntregaNodo entrega(Long id, Long beneficiarioId) {
        return new EntregaNodo(id, "ENT-" + id, EstadoEntrega.PENDIENTE, 9001L, beneficiarioId,
                "Calle " + id, -34.6, -58.4, 10.0, 0.5, 1.0, null,
                LocalDateTime.of(2026, 12, 1, 10, 0), null);
    }

    private static RutaNodo ruta(Long id) {
        return new RutaNodo(id, "R-" + id, EstadoRuta.PLANIFICA,
                LocalDateTime.of(2026, 12, 9, 8, 0), LocalDateTime.of(2026, 12, 9, 12, 0),
                25.0, 240, LocalDateTime.of(2026, 12, 8, 18, 0));
    }

    private static CamionNodo camion(Long id, String patente) {
        return new CamionNodo(id, 50L, patente, EstadoCamion.DISPONIBLE, 1000.0, 10.0, 2.5);
    }

    private static Camion camionEntidad(Long id) {
        Camion camion = new Camion();
        camion.setId(id);
        return camion;
    }
}
