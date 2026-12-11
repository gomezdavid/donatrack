package ar.edu.utn.frba.ddsi.donaciones.domain;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.HistorialEstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion.*;
import static org.junit.jupiter.api.Assertions.*;

public class EstadoDonacionTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 20, 10, 0);
    private static final Long RESPONSABLE = 1L;

    // el diagrama de estados escrito a mano: si alguien cambia EstadoDonacion sin querer, falla aca
    private static final Set<String> TRANSICIONES_VALIDAS = Set.of(
            "Deposito->Asignado", "Deposito->Vencido",
            "Asignado->ListoEntrega", "Asignado->Deposito", "Asignado->Vencido",
            "ListoEntrega->EnTraslado",
            "EnTraslado->Entregado", "EnTraslado->EntregaFallida",
            "EntregaFallida->Asignado", "EntregaFallida->Deposito", "EntregaFallida->Vencido"
    );

    static Stream<Arguments> todosLosPares() {
        return Arrays.stream(EstadoDonacion.values())
                .flatMap(desde -> Arrays.stream(EstadoDonacion.values()).map(hacia -> Arguments.of(desde, hacia)));
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("todosLosPares")
    void cadaParDeEstadosRespetaElDiagrama(EstadoDonacion desde, EstadoDonacion hacia) {
        boolean esperado = TRANSICIONES_VALIDAS.contains(desde + "->" + hacia);
        assertEquals(esperado, desde.puedePasarA(hacia));
    }

    @Test
    void entregadoYVencidoSonFinales() {
        assertTrue(Entregado.esFinal());
        assertTrue(Vencido.esFinal());
        for (EstadoDonacion e : EstadoDonacion.values()) {
            if (e != Entregado && e != Vencido) assertFalse(e.esFinal(), e + " no deberia ser final");
        }
    }

    @Test
    void ningunEstadoPuedePasarANull() {
        for (EstadoDonacion e : EstadoDonacion.values()) assertFalse(e.puedePasarA(null));
    }

    @Test
    void caminoNormalHastaLaEntregaDejaUnRegistroPorCambio() {
        SubDonacion sub = subConPedido();
        sub.ingresarAlDeposito(null, "se realizo una donacion", AHORA);
        sub.cambiarEstado(Asignado, RESPONSABLE, "matchmaking", null, AHORA);
        sub.cambiarEstado(ListoEntrega, RESPONSABLE, "ruta armada", null, AHORA);
        sub.cambiarEstado(EnTraslado, RESPONSABLE, "salio el camion", null, AHORA);
        HistorialEstadoDonacion ultimo = sub.cambiarEstado(Entregado, RESPONSABLE, "recibida", "foto-1", AHORA);

        assertEquals(Entregado, sub.getEstado());
        assertEquals(List.of(Deposito, Asignado, ListoEntrega, EnTraslado, Entregado),
                sub.getHistorial().stream().map(HistorialEstadoDonacion::getEstado).toList());
        assertEquals(EnTraslado, ultimo.getEstadoAnterior());
        assertEquals("foto-1", ultimo.getMediaId());
        assertSame(sub, ultimo.getSubDonacion());
    }

    @Test
    void entregaFallidaSeReplanificaParaLaMismaEntidad() {
        SubDonacion sub = subEn(EnTraslado);
        sub.cambiarEstado(EntregaFallida, RESPONSABLE, "no habia nadie", null, AHORA);
        sub.cambiarEstado(Asignado, RESPONSABLE, "se replanifica", null, AHORA);
        sub.cambiarEstado(ListoEntrega, RESPONSABLE, "nueva ruta", null, AHORA);

        assertEquals(ListoEntrega, sub.getEstado());
    }

    @Test
    void entregaFallidaPuedeVolverAlDepositoOVencerse() {
        SubDonacion libre = subEn(EntregaFallida);
        libre.cambiarEstado(Deposito, null, "se quito del pedido", null, AHORA);
        assertEquals(Deposito, libre.getEstado());

        SubDonacion vencida = subEn(EntregaFallida);
        vencida.cambiarEstado(Vencido, RESPONSABLE, "se vencio en el camino", null, AHORA);
        assertEquals(Vencido, vencida.getEstado());
    }

    @Test
    void enTrasladoNoVuelveDirectoAAsignado() {
        // logistica primero la tiene que marcar como entrega fallida
        SubDonacion sub = subEn(EnTraslado);
        assertRechazaSinTocarNada(sub, Asignado);
    }

    @Test
    void noSePuedeSaltearPasosDelCamino() {
        assertRechazaSinTocarNada(subEn(Deposito), EnTraslado);
        assertRechazaSinTocarNada(subEn(Deposito), Entregado);
        assertRechazaSinTocarNada(subEn(Asignado), EnTraslado);
        assertRechazaSinTocarNada(subEn(ListoEntrega), Deposito);
    }

    @Test
    void desdeUnEstadoFinalNoSeMueveYElMensajeLoDice() {
        SubDonacion sub = subEn(Entregado);
        BusinessException e = assertThrows(BusinessException.class,
                () -> sub.cambiarEstado(Deposito, RESPONSABLE, "x", null, AHORA));
        assertTrue(e.getMessage().contains("estado final"), e.getMessage());

        assertRechazaSinTocarNada(subEn(Vencido), Deposito);
    }

    @Test
    void elMismoEstadoNoEsUnaTransicion() {
        assertRechazaSinTocarNada(subEn(Deposito), Deposito);
        assertRechazaSinTocarNada(subEn(EnTraslado), EnTraslado);
    }

    @Test
    void paraAsignarHaceFaltaUnPedido() {
        SubDonacion sub = SubDonacion.builder().build();
        sub.ingresarAlDeposito(null, "ingreso", AHORA);

        BusinessException e = assertThrows(BusinessException.class,
                () -> sub.cambiarEstado(Asignado, RESPONSABLE, "x", null, AHORA));
        assertTrue(e.getMessage().contains("pedido"), e.getMessage());
        assertEquals(Deposito, sub.getEstado());
        assertEquals(1, sub.getHistorial().size());
    }

    @Test
    void ingresarAlDepositoSoloUnaVez() {
        SubDonacion sub = SubDonacion.builder().build();
        HistorialEstadoDonacion registro = sub.ingresarAlDeposito(null, "ingreso", AHORA);

        assertEquals(Deposito, sub.getEstado());
        assertNull(registro.getEstadoAnterior());
        assertThrows(BusinessException.class, () -> sub.ingresarAlDeposito(null, "otra vez", AHORA));
        assertEquals(1, sub.getHistorial().size());
    }

    @Test
    void sinIngresarAlDepositoNoCambiaDeEstado() {
        SubDonacion sub = subConPedido();
        assertThrows(BusinessException.class, () -> sub.cambiarEstado(Asignado, RESPONSABLE, "x", null, AHORA));
        assertNull(sub.getEstado());
        assertTrue(sub.getHistorial() == null || sub.getHistorial().isEmpty());
    }

    @Test
    void elEstadoNuevoEsObligatorio() {
        SubDonacion sub = subEn(Deposito);
        assertRechazaSinTocarNada(sub, null);
    }

    // arma una subdonacion con pedido y la lleva por un camino valido hasta el estado pedido
    private static SubDonacion subEn(EstadoDonacion objetivo) {
        SubDonacion sub = subConPedido();
        sub.ingresarAlDeposito(null, "ingreso", AHORA);
        List<EstadoDonacion> camino = switch (objetivo) {
            case Deposito -> List.of();
            case Asignado -> List.of(Asignado);
            case ListoEntrega -> List.of(Asignado, ListoEntrega);
            case EnTraslado -> List.of(Asignado, ListoEntrega, EnTraslado);
            case Entregado -> List.of(Asignado, ListoEntrega, EnTraslado, Entregado);
            case EntregaFallida -> List.of(Asignado, ListoEntrega, EnTraslado, EntregaFallida);
            case Vencido -> List.of(Vencido);
        };
        for (EstadoDonacion e : camino) sub.cambiarEstado(e, RESPONSABLE, "preparacion", null, AHORA);
        return sub;
    }

    private static SubDonacion subConPedido() {
        return SubDonacion.builder().pedido(new Pedido(null, 10.0, 0.0)).build();
    }

    // un cambio rechazado no mueve el estado ni deja registro en el historial
    private static void assertRechazaSinTocarNada(SubDonacion sub, EstadoDonacion nuevo) {
        EstadoDonacion antes = sub.getEstado();
        int registros = sub.getHistorial().size();

        assertThrows(BusinessException.class, () -> sub.cambiarEstado(nuevo, RESPONSABLE, "x", null, AHORA));
        assertEquals(antes, sub.getEstado());
        assertEquals(registros, sub.getHistorial().size());
    }
}
