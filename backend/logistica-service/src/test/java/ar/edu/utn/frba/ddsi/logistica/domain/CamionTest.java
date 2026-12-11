package ar.edu.utn.frba.ddsi.logistica.domain;

import static org.junit.jupiter.api.Assertions.*;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import org.junit.jupiter.api.Test;

public class CamionTest {

    @Test
    void crearCamionBuilder() {
        Camion camion = Camion.builder()
                .id(1L)
                .usuarioId(10L)
                .patente("ABC123")
                .capacidadDeVolumen(50.0)
                .altura(2.5)
                .capacidadDeCarga(1000.0)
                .estado(EstadoCamion.DISPONIBLE)
                .build();

        assertNotNull(camion);
        assertEquals(1L, camion.getId());
        assertEquals(10L, camion.getUsuarioId());
        assertEquals("ABC123", camion.getPatente());
        assertEquals(50.0, camion.getCapacidadDeVolumen());
        assertEquals(2.5, camion.getAltura());
        assertEquals(1000.0, camion.getCapacidadDeCarga());
        assertEquals(EstadoCamion.DISPONIBLE, camion.getEstado());
    }
}
