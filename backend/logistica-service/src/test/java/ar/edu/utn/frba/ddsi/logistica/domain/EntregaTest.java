package ar.edu.utn.frba.ddsi.logistica.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import org.junit.jupiter.api.Test;

public class EntregaTest {

    @Test
    void crearEntregaBuilder() {
        Camion camion = Camion.builder().patente("CAM-001").build();

        Entrega entrega = Entrega.builder()
                .id(1L)
                .deliveryCode("DC-001")
                .direccion("Calle Falsa 123")
                .latitud(-34.0)
                .longitud(-58.0)
                .pesoKg(10.0)
                .volumenM3(0.5)
                .cantidad(2.0)
                .estado(EstadoEntrega.PENDIENTE)
                .camionResponsable(camion)
                .build();

        assertNotNull(entrega);
        assertEquals(1L, entrega.getId());
        assertEquals("DC-001", entrega.getDeliveryCode());
        assertEquals(EstadoEntrega.PENDIENTE, entrega.getEstado());
        assertEquals(camion, entrega.getCamionResponsable());
    }

    @Test
    void confirmarRecepcionCambiaEstadoAEntregada() {
        Camion cam = Camion.builder().patente("CAM-001").build();

        Entrega entrega = Entrega.builder()
                .estado(EstadoEntrega.EN_TRASLADO)
                .build();

        entrega.asignarCamion(cam);

        assertEquals(EstadoEntrega.ASIGNADA, entrega.getEstado());
        assertEquals(cam, entrega.getCamionResponsable());
    }

    @Test
    void informarNoRecibidaDejaElMotivoParaRevisar() {
        Entrega entrega = Entrega.builder()
                .estado(EstadoEntrega.EN_TRASLADO)
                .build();

        entrega.informarNoRecibida("Tocamos timbre pero nadie respondio");

        assertEquals(EstadoEntrega.NO_RECIBIDA, entrega.getEstado());
        assertEquals("Tocamos timbre pero nadie respondio", entrega.getMotivoNoRecibida());
        assertTrue(entrega.noEntregada());
    }

    @Test
    void devolverADepositoCambiaEstadoAPendienteYLimpiaResponsable() {
        Camion camion = Camion.builder().patente("CAM-001").build();

        Entrega entrega = Entrega.builder()
                .estado(EstadoEntrega.EN_TRASLADO)
                .camionResponsable(camion)
                .build();

        entrega.devolverADeposito();

        assertEquals(EstadoEntrega.PENDIENTE, entrega.getEstado());
        assertNull(entrega.getCamionResponsable());
    }
}
