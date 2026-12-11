package ar.edu.utn.frba.ddsi.logistica.services.impl;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.SeguimientoCamionResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.mapper.MapperSeguimiento;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.RutaRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.UbicacionRepository;
import ar.edu.utn.frba.ddsi.logistica.services.SeguimientoService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Comparator;

// dashboard de monitoreo: por cada camion de la flota su ultima posicion y el avance
// sobre la ruta que tiene asignada
@Service
@RequiredArgsConstructor
public class SeguimientoServiceImpl implements SeguimientoService {

    // si tiene una ruta en curso es esa; si todavia no salio, la planificada que arranca antes
    static final Comparator<Ruta> MAS_URGENTE = Comparator
            .comparing((Ruta r) -> r.getEstado() != EstadoRuta.EN_CURSO)
            .thenComparing(Ruta::getHorarioEstimadoInicio, Comparator.nullsLast(Comparator.naturalOrder()));

    private final CamionRepository camionRepository;
    private final UbicacionRepository ubicacionRepository;
    private final RutaRepository rutaRepository;

    @Override
    public Pagina<SeguimientoCamionResponse> seguimientoCamiones(Pageable pageable) {
        return Pagina.toDTO(camionRepository.findAllByActivoTrue(pageable), this::seguir);
    }

    private SeguimientoCamionResponse seguir(Camion camion) {
        UbicacionCamion ubicacion = ubicacionRepository.findUltimaUbicacion(camion).orElse(null);
        Ruta ruta = rutaRepository.findNoCompletadasByCamion(camion).stream()
                .min(MAS_URGENTE)
                .orElse(null);
        return MapperSeguimiento.toResponse(camion, ubicacion, ruta);
    }
}
