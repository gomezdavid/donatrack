package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.entrega.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.logistica.events.LogisticaEventPublisher;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
import ar.edu.utn.frba.ddsi.logistica.services.clients.DonacionesClient;
import ar.edu.utn.frba.ddsi.logistica.services.impl.EntregaServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

// la entidad confirma la recepcion o avisa que no le llego la entrega
class ConfirmarEntregaServiceTest {

    private static final Long ENTIDAD = 7L;

    private EntregaRepository entregaRepository;
    private DonacionesClient donacionesClient;
    private LogisticaEventPublisher eventPublisher;
    private EntregaService service;

    private Entrega entrega;

    @BeforeEach
    void setUp() {
        entregaRepository = mock(EntregaRepository.class);
        donacionesClient = mock(DonacionesClient.class);
        eventPublisher = mock(LogisticaEventPublisher.class);
        service = new EntregaServiceImpl(entregaRepository, donacionesClient, eventPublisher);

        Camion camion = Camion.builder().id(3L).usuarioId(30L).patente("AB123CD").build();
        entrega = Entrega.builder()
                .id(12L)
                .beneficiarioId(ENTIDAD)
                .donanteId(5L)
                .estado(EstadoEntrega.EN_TRASLADO)
                .camionResponsable(camion)
                .build();
        when(entregaRepository.findByIdAndActivoTrue(12L)).thenReturn(Optional.of(entrega));
    }

    @Test
    void noRecibidaGuardaElMotivoYLoMandaADonacionesYALaNotificacion() {
        String motivo = "Tocamos timbre pero nadie respondio";

        service.confirmarEntrega(12L, new ConfirmarEntregaRequest(EstadoEntrega.NO_RECIBIDA, motivo, null), ENTIDAD);

        assertEquals(EstadoEntrega.NO_RECIBIDA, entrega.getEstado());
        assertEquals(motivo, entrega.getMotivoNoRecibida());
        // el motivo queda como justificacion de la "Entrega fallida" en donaciones
        verify(donacionesClient).actualziacionEntrega(entrega.getCamionResponsable(), entrega, motivo);
        verify(entregaRepository).save(entrega);
        // entidad, donante y admins reciben el aviso; vuelve al deposito al cerrar la ruta
        verify(eventPublisher).publicarEntregaNoSatisfactoria(entrega, motivo, true);
        verify(eventPublisher, never()).publicarEntregaRealizada(any(), any());
    }

    @Test
    void recibidaPublicaLaEntregaRealizadaConElCamion() {
        service.confirmarEntrega(12L, new ConfirmarEntregaRequest(EstadoEntrega.ENTREGADA, "llego bien", null), ENTIDAD);

        assertEquals(EstadoEntrega.ENTREGADA, entrega.getEstado());
        assertNull(entrega.getMotivoNoRecibida());
        verify(donacionesClient).actualziacionEntrega(entrega.getCamionResponsable(), entrega, "llego bien");
        verify(eventPublisher).publicarEntregaRealizada(entrega, "AB123CD");
        verify(eventPublisher, never()).publicarEntregaNoSatisfactoria(any(), any(), anyBoolean());
    }

    @Test
    void otraEntidadNoPuedeResponderPorLaEntrega() {
        var request = new ConfirmarEntregaRequest(EstadoEntrega.NO_RECIBIDA, "no llego", null);

        assertThrows(AccessDeniedException.class, () -> service.confirmarEntrega(12L, request, 99L));

        assertEquals(EstadoEntrega.EN_TRASLADO, entrega.getEstado());
        verifyNoInteractions(donacionesClient, eventPublisher);
    }

    @Test
    void elAdminPuedeResponderSinSerLaEntidad() {
        service.confirmarEntrega(12L, new ConfirmarEntregaRequest(EstadoEntrega.NO_RECIBIDA, "no llego", null), null);

        assertEquals(EstadoEntrega.NO_RECIBIDA, entrega.getEstado());
    }

    @Test
    void soloSeRespondeUnaEntregaEnTraslado() {
        entrega.setEstado(EstadoEntrega.ASIGNADA);
        var request = new ConfirmarEntregaRequest(EstadoEntrega.NO_RECIBIDA, "no llego", null);

        assertThrows(BadRequestException.class, () -> service.confirmarEntrega(12L, request, ENTIDAD));
        verifyNoInteractions(donacionesClient, eventPublisher);
    }
}
