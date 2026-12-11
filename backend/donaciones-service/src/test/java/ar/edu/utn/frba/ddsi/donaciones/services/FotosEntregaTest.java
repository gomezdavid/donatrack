package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.FotoEntrega;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.HistorialEstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.BienesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.FotosEntregaRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.HistorialEstadoDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.MediaServiceClient;
import ar.edu.utn.frba.ddsi.donaciones.services.impl.ImagenServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

// la entidad puede cargar varias fotos de la donacion que recibio
class FotosEntregaTest {

    private MediaServiceClient mediaClient;
    private HistorialEstadoDonacionesRepository historialRepository;
    private SubDonacionesRepository subDonacionesRepository;
    private FotosEntregaRepository fotosRepository;
    private ImagenService service;

    private HistorialEstadoDonacion entregado;

    @BeforeEach
    void setUp() {
        mediaClient = mock(MediaServiceClient.class);
        historialRepository = mock(HistorialEstadoDonacionesRepository.class);
        subDonacionesRepository = mock(SubDonacionesRepository.class);
        fotosRepository = mock(FotosEntregaRepository.class);
        service = new ImagenServiceImpl(mediaClient, historialRepository, mock(BienesRepository.class),
                subDonacionesRepository, fotosRepository);

        entregado = HistorialEstadoDonacion.builder().build();
        entregado.setId(50L);
        when(historialRepository.findByIdAndActivoTrue(50L)).thenReturn(Optional.of(entregado));
        when(subDonacionesRepository.findByIdAndActivoTrue(12L)).thenReturn(Optional.of(new SubDonacion()));
    }

    @Test
    void cadaFotoSeSumaYLaPrimeraQuedaDePortada() throws Exception {
        when(mediaClient.upload(any())).thenReturn("media-1", "media-2");
        when(fotosRepository.countByHistorialIdAndActivoTrue(50L)).thenReturn(0L, 1L);

        service.createForEstadoSubdonacion(50L, foto("a.jpg"));
        service.createForEstadoSubdonacion(50L, foto("b.jpg"));

        ArgumentCaptor<FotoEntrega> guardadas = ArgumentCaptor.forClass(FotoEntrega.class);
        verify(fotosRepository, times(2)).save(guardadas.capture());
        assertEquals(List.of("media-1", "media-2"), guardadas.getAllValues().stream().map(FotoEntrega::getMediaId).toList());
        assertSame(entregado, guardadas.getAllValues().getFirst().getHistorial());
        // la portada no se pisa con la segunda
        assertEquals("media-1", entregado.getMediaId());
    }

    @Test
    void noSePasaDelMaximoDeFotos() throws Exception {
        when(fotosRepository.countByHistorialIdAndActivoTrue(50L)).thenReturn(10L);

        assertThrows(BadRequestException.class, () -> service.createForEstadoSubdonacion(50L, foto("c.jpg")));
        verify(mediaClient, never()).upload(any());
    }

    @Test
    void listaLasFotosEnOrdenYDevuelveCadaUnaPorIndice() {
        when(fotosRepository.findAllByHistorialSubDonacionIdAndActivoTrueOrderByIdAsc(12L)).thenReturn(List.of(
                FotoEntrega.builder().mediaId("media-1").build(),
                FotoEntrega.builder().mediaId("media-2").build()));
        when(mediaClient.download("media-2")).thenReturn(ResponseEntity.ok(new byte[]{1, 2}));

        assertEquals(List.of("media-1", "media-2"), service.getFotosEntrega(12L));
        assertArrayEquals(new byte[]{1, 2}, service.getFotoEntrega(12L, 1).getBody());
        assertThrows(ResourceNotFoundException.class, () -> service.getFotoEntrega(12L, 2));
    }

    @Test
    void lasEntregasViejasMuestranLaFotoDelEstado() {
        when(fotosRepository.findAllByHistorialSubDonacionIdAndActivoTrueOrderByIdAsc(12L)).thenReturn(List.of());
        HistorialEstadoDonacion viejo = HistorialEstadoDonacion.builder().mediaId("media-vieja").build();
        when(historialRepository.findFirstBySubDonacionIdAndActivoTrueOrderByFechaAltaDesc(12L)).thenReturn(Optional.of(viejo));

        assertEquals(List.of("media-vieja"), service.getFotosEntrega(12L));
    }

    private MockMultipartFile foto(String nombre) {
        return new MockMultipartFile("file", nombre, "image/jpeg", new byte[]{1, 2, 3});
    }
}
