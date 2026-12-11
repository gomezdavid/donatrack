package ar.edu.utn.frba.ddsi.logistica.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

public class RutaTest {

    @Test
    void crearRutaBuilder() {
        Camion camion = Camion.builder().patente("ABC123").build();
        Ruta ruta = Ruta.builder()
                .id(1L)
                .assignedRouteId("R-001")
                .camion(camion)
                .estado(EstadoRuta.PLANIFICA)
                .distanciaTotalKm(100.0)
                .duracionTotalMins(120)
                .build();

        assertNotNull(ruta);
        assertEquals(1L, ruta.getId());
        assertEquals("R-001", ruta.getAssignedRouteId());
        assertEquals(EstadoRuta.PLANIFICA, ruta.getEstado());
        assertEquals("ABC123", ruta.getCamion().getPatente());
    }

    @Test
    void iniciarRecorridoCambiaEstadoAEnCursoYPoneEntregasEnTraslado() {
        Entrega e1 = Entrega.builder().estado(EstadoEntrega.ASIGNADA).build();
        Entrega e2 = Entrega.builder().estado(EstadoEntrega.ASIGNADA).build();

        Destino d1 = new Destino(1, LocalDateTime.now(), e1);
        Destino d2 = new Destino(2, LocalDateTime.now(), e2);

        Camion camion = Camion.builder().patente("AB123CD").estado(EstadoCamion.DISPONIBLE).build();
        Ruta ruta = Ruta.builder()
                .estado(EstadoRuta.PLANIFICA)
                .camion(camion)
                .destinos(List.of(d1, d2))
                .build();

        ruta.iniciarRecorrido();

        // el camion queda ocupado mientras hace la ruta y vuelve a estar disponible al terminarla
        assertEquals(EstadoCamion.OCUPADO, camion.getEstado());

        assertEquals(EstadoRuta.EN_CURSO, ruta.getEstado());
        assertEquals(EstadoEntrega.EN_TRASLADO, e1.getEstado());
        assertEquals(EstadoEntrega.EN_TRASLADO, e2.getEstado());
    }

    // cada entrega la confirma la entidad (entregada o no recibida): terminar la ruta no las da
    // por entregadas. Las no recibidas vuelven al deposito en RutaServiceImpl.finalizarRecorrido
    @Test
    void completarCambiaEstadoACompletadaYNoTocaLoQueRespondieronLasEntidades() {
        Entrega e1 = Entrega.builder().estado(EstadoEntrega.ENTREGADA).build();
        Entrega e2 = Entrega.builder().estado(EstadoEntrega.NO_RECIBIDA).build();
        Entrega e3 = Entrega.builder().estado(EstadoEntrega.EN_TRASLADO).build();

        Destino d1 = new Destino(1, LocalDateTime.now(), e1);
        Destino d2 = new Destino(2, LocalDateTime.now(), e2);
        Destino d3 = new Destino(3, LocalDateTime.now(), e3);

        Camion camion = Camion.builder().patente("AB123CD").estado(EstadoCamion.OCUPADO).build();
        Ruta ruta = Ruta.builder()
                .estado(EstadoRuta.EN_CURSO)
                .camion(camion)
                .destinos(List.of(d1, d2, d3))
                .build();

        ruta.completar();

        // el camion queda ocupado mientras hace la ruta y vuelve a estar disponible al terminarla
        assertEquals(EstadoCamion.DISPONIBLE, camion.getEstado());

        assertEquals(EstadoRuta.COMPLETADA, ruta.getEstado());
        assertEquals(EstadoEntrega.ENTREGADA, e1.getEstado());
        assertEquals(EstadoEntrega.NO_RECIBIDA, e2.getEstado());
        assertEquals(EstadoEntrega.EN_TRASLADO, e3.getEstado());
    }
}
