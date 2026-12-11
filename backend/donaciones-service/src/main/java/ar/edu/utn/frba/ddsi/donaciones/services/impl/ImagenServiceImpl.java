package ar.edu.utn.frba.ddsi.donaciones.services.impl;

import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.FotoEntrega;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.HistorialEstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.BienesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.FotosEntregaRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.HistorialEstadoDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.SubDonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.services.ImagenService;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.MediaServiceClient;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ImagenServiceImpl implements ImagenService {
    private final MediaServiceClient mediaClient;

    private final HistorialEstadoDonacionesRepository histEstRepository;
    private final BienesRepository bienesRepository;
    private final SubDonacionesRepository subDonRepository;
    private final FotosEntregaRepository fotosRepository;

    private static final Set<String> TIPOS_PERMITIDOS = Set.of("image/jpeg", "image/png", "image/webp");
    static final int MAX_FOTOS_POR_ENTREGA = 10;

    @Override
    public String create(MultipartFile file) {
        validar(file);
        try { return mediaClient.upload(file); }
        catch (Exception e) { throw new BadRequestException("No se pudo almacenar la imagen"); }
    }

    @Override
    public ResponseEntity<byte[]> getImagen(String mediaId) {
        try { return mediaClient.download(mediaId); }
        catch (Exception e) { throw new ResourceNotFoundException("Imagen no encontrada"); }
    }

    @Override
    public void delete(String mediaId) {
        if (mediaId != null) mediaClient.delete(mediaId);
    }

    // la entidad puede subir varias fotos de lo que recibio: cada llamada suma una. la primera
    // queda tambien en el estado como portada (es la que muestran la galeria y las tarjetas)
    @Override
    @Transactional
    public String createForEstadoSubdonacion(Long id, MultipartFile file) {
        HistorialEstadoDonacion estado = histEstRepository.findByIdAndActivoTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("estado no existe"));
        if (fotosRepository.countByHistorialIdAndActivoTrue(id) >= MAX_FOTOS_POR_ENTREGA)
            throw new BadRequestException("Se pueden subir hasta " + MAX_FOTOS_POR_ENTREGA + " fotos por entrega");

        String mediaId = create(file);
        fotosRepository.save(FotoEntrega.builder().historial(estado).mediaId(mediaId).build());
        if (estado.getMediaId() == null) {
            estado.setMediaId(mediaId);
            histEstRepository.save(estado);
        }
        return mediaId;
    }

    @Override
    public List<String> getFotosEntrega(Long subDonacionId) {
        getSubDonacion(subDonacionId);
        List<String> fotos = fotosRepository.findAllByHistorialSubDonacionIdAndActivoTrueOrderByIdAsc(subDonacionId)
                .stream()
                .map(FotoEntrega::getMediaId)
                .toList();
        if (!fotos.isEmpty()) return fotos;

        // las entregas confirmadas antes de poder subir varias fotos solo tienen la del estado
        return histEstRepository.findFirstBySubDonacionIdAndActivoTrueOrderByFechaAltaDesc(subDonacionId)
                .map(HistorialEstadoDonacion::getMediaId)
                .map(List::of)
                .orElse(List.of());
    }

    @Override
    public ResponseEntity<byte[]> getFotoEntrega(Long subDonacionId, int indice) {
        List<String> fotos = getFotosEntrega(subDonacionId);
        if (indice < 0 || indice >= fotos.size()) throw new ResourceNotFoundException("imagen no encontrada");
        return getImagen(fotos.get(indice));
    }

    @Override
    public ResponseEntity<byte[]> getImagenBySubDonacion(Long id) {
        SubDonacion sub = getSubDonacion(id);

        if(sub.getEstado() == EstadoDonacion.Entregado)
            return getimagenEntregado(id);
        return getimagenBien(id);
    }


    private ResponseEntity<byte[]> getimagenBien(Long id) {
        Optional<Bien> ultimo = bienesRepository.findPrimeroConMedia(id);
        Bien bien = ultimo.orElseThrow(() -> new ResourceNotFoundException("imagen no encontrada"));
        if (bien.getMediaId() == null) throw new ResourceNotFoundException("imagen no encontrada");
        return getImagen(bien.getMediaId());
    }

    private ResponseEntity<byte[]> getimagenEntregado(Long id) {
        Optional<HistorialEstadoDonacion> ultimo = histEstRepository
                .findFirstBySubDonacionIdAndActivoTrueOrderByFechaAltaDesc(id);
        HistorialEstadoDonacion estado = ultimo.orElseThrow(() -> new ResourceNotFoundException("imagen no encontrada"));
        if (estado.getMediaId() == null) throw new ResourceNotFoundException("imagen no encontrada");
        return getImagen(estado.getMediaId());
    }

    private SubDonacion getSubDonacion(Long id) {
        return subDonRepository.findByIdAndActivoTrue(id).orElseThrow(()-> new ResourceNotFoundException("la subdonacion no existe"));
    }

    private void validar(MultipartFile file) {
        if (file == null || file.isEmpty()) throw new BadRequestException("Archivo vacío");
        if (file.getSize() > 10L * 1024 * 1024) throw new BadRequestException("La imagen supera el máximo de 10 MB");
        if (!TIPOS_PERMITIDOS.contains(file.getContentType())) throw new BadRequestException("Tipo de imagen no permitida");
    }
}
