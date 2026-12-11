package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.filtro.UbicacionFiltro;
import ar.edu.utn.frba.ddsi.logistica.dto.ubicacion.UbicacionResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.UbicacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.impl.UbicacionServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// el listado de ultimas posiciones tiene que devolver, por camion, lo mismo que /{camionId}
class UbicacionServiceTest {

    private final LocalDateTime t0 = LocalDateTime.of(2026, 12, 9, 10, 0);

    private UbicacionRepository ubicacionRepository;
    private CamionRepository camionRepository;
    private UbicacionService service;

    private Camion camion1;
    private Camion camion2;
    private Camion camion3;

    @BeforeEach
    void setUp() {
        ubicacionRepository = mock(UbicacionRepository.class);
        camionRepository = mock(CamionRepository.class);
        service = new UbicacionServiceImpl(ubicacionRepository, camionRepository);

        camion1 = camion(1L, "AA111AA");
        camion2 = camion(2L, "BB222BB");
        camion3 = camion(3L, "CC333CC");
    }

    @Test
    void elOrdenEligeElMayorTimestampYDesempataPorElUltimoGuardado() {
        UbicacionCamion vieja = ubicacion(10L, camion1, t0);
        UbicacionCamion nueva = ubicacion(11L, camion1, t0.plusMinutes(5));
        UbicacionCamion empatada = ubicacion(12L, camion1, t0.plusMinutes(5));
        // llega un reporte atrasado del gps: se guarda despues pero es mas viejo
        UbicacionCamion atrasada = ubicacion(13L, camion1, t0.minusMinutes(1));

        List<UbicacionCamion> todas = new ArrayList<>(List.of(vieja, atrasada, nueva, empatada));
        todas.sort(UbicacionCamion.MAS_RECIENTE_PRIMERO);

        assertEquals(List.of(empatada, nueva, vieja, atrasada), todas);
    }

    @Test
    void devuelveUnaPosicionPorCamionLaMasRecienteYOrdenadas() {
        UbicacionCamion ultimaDel1 = ubicacion(20L, camion1, t0.plusMinutes(1));
        UbicacionCamion ultimaDel2 = ubicacion(21L, camion2, t0.plusMinutes(7));
        when(camionRepository.findAllByActivoTrue(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(camion1, camion2, camion3)));
        when(ubicacionRepository.findUltimaUbicacion(camion1)).thenReturn(Optional.of(ultimaDel1));
        when(ubicacionRepository.findUltimaUbicacion(camion2)).thenReturn(Optional.of(ultimaDel2));
        // el camion 3 nunca reporto
        when(ubicacionRepository.findUltimaUbicacion(camion3)).thenReturn(Optional.empty());

        Pagina<UbicacionResponse> pagina = service.obtenerUltimasUbicaciones(null, PageRequest.of(0, 20));

        assertEquals(2, pagina.elementos().size());
        assertEquals(2L, pagina.elementos().get(0).camion().id());
        assertEquals(t0.plusMinutes(7), pagina.elementos().get(0).timestamp());
        assertEquals(1L, pagina.elementos().get(1).camion().id());
        assertEquals(1, pagina.totalPag());
    }

    @Test
    void conFiltroSoloConsultaLosCamionesPedidos() {
        when(camionRepository.findAllByIdInAndActivoTrue(List.of(2L))).thenReturn(List.of(camion2));
        when(ubicacionRepository.findUltimaUbicacion(camion2))
                .thenReturn(Optional.of(ubicacion(30L, camion2, t0)));

        Pagina<UbicacionResponse> pagina =
                service.obtenerUltimasUbicaciones(new UbicacionFiltro(List.of(2L)), PageRequest.of(0, 20));

        assertEquals(1, pagina.elementos().size());
        assertEquals(2L, pagina.elementos().getFirst().camion().id());
        verify(camionRepository, never()).findAllByActivoTrue(any());
        verify(ubicacionRepository, never()).findUltimaUbicacion(camion1);
    }

    @Test
    void paginaSobreLasUltimasPosiciones() {
        when(camionRepository.findAllByActivoTrue(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(camion1, camion2, camion3)));
        when(ubicacionRepository.findUltimaUbicacion(camion1)).thenReturn(Optional.of(ubicacion(1L, camion1, t0.plusMinutes(3))));
        when(ubicacionRepository.findUltimaUbicacion(camion2)).thenReturn(Optional.of(ubicacion(2L, camion2, t0.plusMinutes(2))));
        when(ubicacionRepository.findUltimaUbicacion(camion3)).thenReturn(Optional.of(ubicacion(3L, camion3, t0.plusMinutes(1))));

        Pagina<UbicacionResponse> segunda = service.obtenerUltimasUbicaciones(null, PageRequest.of(1, 2));

        assertEquals(1, segunda.elementos().size());
        assertEquals(3L, segunda.elementos().getFirst().camion().id());
        assertEquals(2, segunda.totalPag());

        Pagina<UbicacionResponse> fueraDeRango = service.obtenerUltimasUbicaciones(null, PageRequest.of(5, 2));
        assertTrue(fueraDeRango.elementos().isEmpty());
    }

    private Camion camion(Long id, String patente) {
        return Camion.builder().id(id).patente(patente).build();
    }

    private UbicacionCamion ubicacion(Long id, Camion camion, LocalDateTime timestamp) {
        return UbicacionCamion.builder()
                .id(id)
                .camion(camion)
                .latitud(-34.6)
                .longitud(-58.4)
                .velocidad(30.0)
                .timestamp(timestamp)
                .build();
    }
}
