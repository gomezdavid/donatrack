package ar.edu.utn.frba.ddsi.logistica.services.impl;


import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.filtro.UbicacionFiltro;
import ar.edu.utn.frba.ddsi.logistica.dto.ubicacion.UbicacionResponse;
import ar.edu.utn.frba.ddsi.logistica.events.dto.UbicacionRequestDTO;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperCamion;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.UbicacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.UbicacionService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class UbicacionServiceImpl implements UbicacionService {

    private final UbicacionRepository ubicacionRepository;
    private final CamionRepository camionRepository;

    @Override
    public void registrarUbicacion(UbicacionRequestDTO request) {
        Camion camion = getCamion(request.camionId());

        UbicacionCamion ubicacion = UbicacionCamion.builder()
                .camion(camion)
                .latitud(request.latitud())
                .longitud(request.longitud())
                .velocidad(request.velocidad())
                .timestamp(request.timestamp() != null ? request.timestamp() : LocalDateTime.now())
                .build();

        ubicacionRepository.save(ubicacion);
    }

    @Override
    public UbicacionCamion obtenerUltimaUbicacion(String camionId) {
        Camion camion = getCamion(camionId);

        return ubicacionRepository.findUltimaUbicacion(camion)
                .orElseThrow(() -> new ResourceNotFoundException("Sin ubicacion para camion: " + camionId));
    }

    // una posicion por camion (la mas reciente, con la misma consulta que /{camionId}), ordenadas
    // de la mas nueva a la mas vieja. los camiones que todavia no reportaron no aparecen.
    // se arma por camion porque la flota es chica y asi no se trae todo el historial a memoria
    @Override
    public Pagina<UbicacionResponse> obtenerUltimasUbicaciones(UbicacionFiltro filtro, Pageable pageable) {
        List<UbicacionCamion> ultimas = camionesConsultados(filtro).stream()
                .map(ubicacionRepository::findUltimaUbicacion)
                .flatMap(Optional::stream)
                .sorted(UbicacionCamion.MAS_RECIENTE_PRIMERO)
                .toList();

        int inicio = (int) Math.min(pageable.getOffset(), ultimas.size());
        int fin = Math.min(inicio + pageable.getPageSize(), ultimas.size());

        return Pagina.toDTO(
                new PageImpl<>(ultimas.subList(inicio, fin), pageable, ultimas.size()),
                MapperCamion::toResponse
        );
    }

    private List<Camion> camionesConsultados(UbicacionFiltro filtro) {
        if (filtro != null && filtro.camionIds() != null && !filtro.camionIds().isEmpty())
            return camionRepository.findAllByIdInAndActivoTrue(filtro.camionIds());
        return camionRepository.findAllByActivoTrue(PageRequest.of(0, Integer.MAX_VALUE)).getContent();
    }

    private Camion getCamion(String camionId) {
        return camionRepository.findByIdAndActivoTrue(Long.valueOf(camionId))
                .orElseThrow(() -> new ResourceNotFoundException("Camion no encontrado: " + camionId));
    }
}
