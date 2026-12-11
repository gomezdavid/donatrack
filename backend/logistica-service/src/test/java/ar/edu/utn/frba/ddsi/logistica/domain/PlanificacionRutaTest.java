package ar.edu.utn.frba.ddsi.logistica.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoPlanificacion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.PlanificacionRuta;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

public class PlanificacionRutaTest {

    @Test
    void constructorCreaPlanificacionPendiente() {
        List<String> deliveryCodes = List.of("DC-001", "DC-002");
        PlanificacionRuta planificacion = new PlanificacionRuta("REQ-001", deliveryCodes);

        assertNull(planificacion.getId());
        assertEquals("REQ-001", planificacion.getRequestId());
        assertEquals(deliveryCodes, planificacion.getDeliveryCodes());
        assertEquals(EstadoPlanificacion.PENDIENTE, planificacion.getEstado());
        assertEquals(LocalDate.now(), planificacion.getFechaPlanificacion());
        assertNotNull(planificacion.getFechaSolicitud());
        assertNull(planificacion.getDeliveriesNoAsignadas());
        assertNull(planificacion.getFechaRespuesta());
    }

    @Test
    void completarPlanifiacionCambiaEstadoYAsignaNoAsignadas() {
        List<String> deliveryCodes = List.of("DC-001", "DC-002", "DC-003");
        PlanificacionRuta planificacion = new PlanificacionRuta("REQ-001", deliveryCodes);

        List<String> noAsignadas = List.of("DC-003");
        planificacion.completarPlanifiacion(noAsignadas);

        assertEquals(EstadoPlanificacion.COMPLETADA, planificacion.getEstado());
        assertEquals(noAsignadas, planificacion.getDeliveriesNoAsignadas());
        assertNotNull(planificacion.getFechaRespuesta());
    }
}
