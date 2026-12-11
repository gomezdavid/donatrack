package ar.edu.utn.frba.ddsi.donaciones.domain;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoPrioridad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class ParametrosMatchmakingTest {

    private static final double DELTA = 1e-9;

    @Test
    void losValoresPorDefectoSonLosDeLaConsigna() {
        ParametrosMatchmaking p = ParametrosMatchmaking.porDefecto();

        assertEquals(0.4, p.getPesoTextual(), DELTA);
        assertEquals(0.4, p.getPesoVolumen(), DELTA);
        assertEquals(0.2, p.getPesoTipo(), DELTA);
        assertEquals(0.1, p.getFactorSuavizado(), DELTA);
        assertEquals(1.0, p.getPesoTextual() + p.getPesoVolumen() + p.getPesoTipo(), DELTA);
    }

    @Test
    void losPesosQueEstabanFijosEnElCodigoSeRechazanPorqueSuman12() {
        BusinessException e = assertThrows(BusinessException.class,
                () -> new ParametrosMatchmaking(0.6, 0.4, 0.2, 0.5));
        assertTrue(e.getMessage().contains("sumar 1"), e.getMessage());
        assertTrue(e.getMessage().contains("1.200"), e.getMessage());
    }

    @Test
    void aceptaPesosQueSumanUnoConRedondeoDelFormulario() {
        // 0.33 + 0.33 + 0.34 y 0.1 + 0.2 + 0.7 (que en double no da 1 exacto)
        assertDoesNotThrow(() -> new ParametrosMatchmaking(0.33, 0.33, 0.34, 0.1));
        assertDoesNotThrow(() -> new ParametrosMatchmaking(0.1, 0.2, 0.7, 0.1));
        assertDoesNotThrow(() -> new ParametrosMatchmaking(1.0, 0.0, 0.0, 1.0));
    }

    static Stream<Arguments> valoresInvalidos() {
        return Stream.of(
                Arguments.of(null, 0.5, 0.5, 0.1),
                Arguments.of(0.5, null, 0.5, 0.1),
                Arguments.of(0.5, 0.5, null, 0.1),
                Arguments.of(0.5, 0.5, 0.0, null),
                Arguments.of(-0.2, 0.6, 0.6, 0.1),
                Arguments.of(1.2, -0.1, -0.1, 0.1),
                Arguments.of(Double.NaN, 0.5, 0.5, 0.1),
                Arguments.of(0.3, 0.3, 0.3, 0.1),
                Arguments.of(0.4, 0.4, 0.2, 0.0),
                Arguments.of(0.4, 0.4, 0.2, -0.1),
                Arguments.of(0.4, 0.4, 0.2, 1.5),
                Arguments.of(0.4, 0.4, 0.2, Double.NaN)
        );
    }

    @ParameterizedTest(name = "a1={0} a2={1} a3={2} alfa={3}")
    @MethodSource("valoresInvalidos")
    void rechazaValoresFueraDeRango(Double a1, Double a2, Double a3, Double alfa) {
        assertThrows(BusinessException.class, () -> new ParametrosMatchmaking(a1, a2, a3, alfa));
    }

    @Test
    void siLaActualizacionEsInvalidaNoTocaLosValoresAnteriores() {
        ParametrosMatchmaking p = ParametrosMatchmaking.porDefecto();
        assertThrows(BusinessException.class, () -> p.actualizar(0.5, 0.5, 0.5, 0.2));

        assertEquals(0.4, p.getPesoTextual(), DELTA);
        assertEquals(0.4, p.getPesoVolumen(), DELTA);
        assertEquals(0.2, p.getPesoTipo(), DELTA);
        assertEquals(0.1, p.getFactorSuavizado(), DELTA);
    }

    @Test
    void puntajeSemanticoEsLaSumaPonderada() {
        ParametrosMatchmaking p = new ParametrosMatchmaking(0.5, 0.3, 0.2, 0.1);
        // 0.5·0.8² + 0.3·0.5 + 0.2·1
        assertEquals(0.67, p.puntajeSemantico(0.8, 0.5, 1), DELTA);
    }

    @Test
    void puntajeSubAtendidosUsaAlfa() {
        ParametrosMatchmaking p = new ParametrosMatchmaking(0.4, 0.4, 0.2, 0.1);
        assertEquals(1.0, p.puntajeSubAtendidos(0), DELTA);
        // 1 / (1 + 0.1·10)
        assertEquals(0.5, p.puntajeSubAtendidos(10), DELTA);

        ParametrosMatchmaking alfaAlto = new ParametrosMatchmaking(0.4, 0.4, 0.2, 0.5);
        assertEquals(1.0 / 6, alfaAlto.puntajeSubAtendidos(10), DELTA);
    }

    @Test
    void elAlgoritmoSemanticoUsaLosPesosConfigurados() {
        // χ1 = 0 (textos sin nada en comun), χ2 = 5/10 = 0.5, χ3 = 1 (no es recurrente)
        Bien bien = mock(Bien.class);
        when(bien.getDescripcion()).thenReturn("abc");
        SubDonacion sub = SubDonacion.builder().bienes(List.of(bien)).cantidad(5.0).build();

        Pedido pedido = mock(Pedido.class);
        when(pedido.getCantidadObjetivo()).thenReturn(10.0);
        Necesidad necesidad = mock(Necesidad.class);
        when(necesidad.getDescripcion()).thenReturn("xyz");
        when(necesidad.getPedido(any(SubDonacion.class))).thenReturn(Optional.of(pedido));
        when(necesidad.esRecurrente()).thenReturn(false);

        AlgoritmoCompatibilidadSemantica algoritmo = new AlgoritmoCompatibilidadSemantica();

        // 0.4·0 + 0.4·0.5 + 0.2·1
        assertEquals(0.4, algoritmo.calcularPuntaje(sub, necesidad, ParametrosMatchmaking.porDefecto()), DELTA);
        // 0.2·0 + 0.3·0.5 + 0.5·1
        assertEquals(0.65, algoritmo.calcularPuntaje(sub, necesidad, new ParametrosMatchmaking(0.2, 0.3, 0.5, 0.1)), DELTA);
        // sin parametros usa los de la consigna
        assertEquals(0.4, algoritmo.calcularPuntaje(sub, necesidad), DELTA);
    }

    @Test
    void elAlgoritmoDePrioridadUsaElAlfaConfigurado() {
        Beneficiario beneficiario = mock(Beneficiario.class);
        when(beneficiario.getCantActual()).thenReturn(10L);
        Necesidad necesidad = mock(Necesidad.class);
        when(necesidad.getBeneficiario()).thenReturn(beneficiario);

        AlgoritmoPrioridad algoritmo = new AlgoritmoPrioridad();
        SubDonacion sub = SubDonacion.builder().build();

        assertEquals(0.5, algoritmo.calcularPuntaje(sub, necesidad, ParametrosMatchmaking.porDefecto()), DELTA);
        assertEquals(1.0 / 6, algoritmo.calcularPuntaje(sub, necesidad, new ParametrosMatchmaking(0.4, 0.4, 0.2, 0.5)), DELTA);
    }

    @Test
    void unBeneficiarioSinDonacionesTienePrioridadMaxima() {
        Beneficiario beneficiario = mock(Beneficiario.class);
        when(beneficiario.getCantActual()).thenReturn(null);
        Necesidad necesidad = mock(Necesidad.class);
        when(necesidad.getBeneficiario()).thenReturn(beneficiario);

        assertEquals(1.0, new AlgoritmoPrioridad().calcularPuntaje(
                SubDonacion.builder().build(), necesidad, ParametrosMatchmaking.porDefecto()), DELTA);
    }
}
