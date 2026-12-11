package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.ParadaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.SeguimientoCamionResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.UbicacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.impl.SeguimientoServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// lo que ve el administrador en el dashboard de monitoreo de camiones
class SeguimientoServiceTest {

    private final LocalDateTime hoy = LocalDateTime.of(2026, 12, 9, 8, 0);

    private CamionRepository camionRepository;
    private UbicacionRepository ubicacionRepository;
    private RutaRepository rutaRepository;
    private SeguimientoService service;

    private Camion enRuta;
    private Camion libre;

    @BeforeEach
    void setUp() {
        camionRepository = mock(CamionRepository.class);
        ubicacionRepository = mock(UbicacionRepository.class);
        rutaRepository = mock(RutaRepository.class);
        service = new SeguimientoServiceImpl(camionRepository, ubicacionRepository, rutaRepository);

        enRuta = Camion.builder().id(1L).patente("AA111AA").estado(EstadoCamion.OCUPADO).build();
        libre = Camion.builder().id(2L).patente("BB222BB").estado(EstadoCamion.DISPONIBLE).build();
        when(camionRepository.findAllByActivoTrue(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(enRuta, libre), PageRequest.of(0, 20), 2));
    }

    @Test
    void muestraPosicionVelocidadYAvanceDeLaRutaEnCurso() {
        when(ubicacionRepository.findUltimaUbicacion(enRuta)).thenReturn(Optional.of(UbicacionCamion.builder()
                .id(9L).camion(enRuta).latitud(-34.6).longitud(-58.4).velocidad(42.5).timestamp(hoy.plusHours(1))
                .build()));
        Ruta enCurso = ruta(10L, EstadoRuta.EN_CURSO, hoy,
                destino(2, 102L, EstadoEntrega.EN_TRASLADO),
                destino(1, 101L, EstadoEntrega.ENTREGADA),
                destino(3, 103L, EstadoEntrega.NO_RECIBIDA));
        Ruta deManiana = ruta(11L, EstadoRuta.PLANIFICA, hoy.plusDays(1), destino(1, 104L, EstadoEntrega.ASIGNADA));
        when(rutaRepository.findNoCompletadasByCamion(enRuta)).thenReturn(List.of(deManiana, enCurso));
        when(ubicacionRepository.findUltimaUbicacion(libre)).thenReturn(Optional.empty());
        when(rutaRepository.findNoCompletadasByCamion(libre)).thenReturn(List.of());

        Pagina<SeguimientoCamionResponse> pagina = service.seguimientoCamiones(PageRequest.of(0, 20));

        SeguimientoCamionResponse primero = pagina.elementos().getFirst();
        assertEquals("AA111AA", primero.camion().patente());
        assertEquals(42.5, primero.posicion().velocidad());
        assertEquals(hoy.plusHours(1), primero.posicion().timestamp());
        // la ruta en curso le gana a la planificada para mañana
        assertEquals(10L, primero.ruta().id());
        assertEquals(EstadoRuta.EN_CURSO, primero.ruta().estado());
        // la entregada y la no recibida ya fueron visitadas, falta la parada 2
        assertEquals(2, primero.ruta().paradasVisitadas());
        assertEquals(3, primero.ruta().paradasTotales());
        assertEquals(2, primero.ruta().proximaParada());
        assertEquals(List.of(1, 2, 3), primero.ruta().paradas().stream().map(ParadaResponse::orden).toList());

        SeguimientoCamionResponse segundo = pagina.elementos().get(1);
        assertNull(segundo.posicion());
        assertNull(segundo.ruta());
    }

    @Test
    void sinRutaEnCursoMuestraLaPlanificadaQueSaleAntes() {
        when(ubicacionRepository.findUltimaUbicacion(any())).thenReturn(Optional.empty());
        Ruta pasadoManiana = ruta(20L, EstadoRuta.PLANIFICA, hoy.plusDays(2), destino(1, 201L, EstadoEntrega.ASIGNADA));
        Ruta maniana = ruta(21L, EstadoRuta.PLANIFICA, hoy.plusDays(1), destino(1, 202L, EstadoEntrega.ASIGNADA));
        when(rutaRepository.findNoCompletadasByCamion(enRuta)).thenReturn(List.of(pasadoManiana, maniana));
        when(rutaRepository.findNoCompletadasByCamion(libre)).thenReturn(List.of());

        SeguimientoCamionResponse fila = service.seguimientoCamiones(PageRequest.of(0, 20)).elementos().getFirst();

        assertEquals(21L, fila.ruta().id());
        assertEquals(0, fila.ruta().paradasVisitadas());
        // hasta que no arranca no hay proxima parada
        assertNull(fila.ruta().proximaParada());
    }

    private Ruta ruta(Long id, EstadoRuta estado, LocalDateTime inicio, Destino... destinos) {
        return Ruta.builder()
                .id(id)
                .camion(enRuta)
                .estado(estado)
                .horarioEstimadoInicio(inicio)
                .horarioEstimadoFin(inicio.plusHours(4))
                .destinos(List.of(destinos))
                .build();
    }

    private Destino destino(int orden, Long entregaId, EstadoEntrega estado) {
        Entrega entrega = Entrega.builder()
                .id(entregaId)
                .direccion("Calle " + orden)
                .latitud(-34.6 + orden / 100.0)
                .longitud(-58.4)
                .estado(estado)
                .build();
        return new Destino(orden, hoy.plusHours(orden), entrega);
    }
}
