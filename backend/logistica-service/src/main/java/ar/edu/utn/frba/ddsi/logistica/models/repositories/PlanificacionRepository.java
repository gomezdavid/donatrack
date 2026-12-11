package ar.edu.utn.frba.ddsi.logistica.models.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.PlanificacionRuta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface PlanificacionRepository {
    PlanificacionRuta save(PlanificacionRuta planificacion);
    Optional<PlanificacionRuta> findByIdAndActivoTrue(Long id);
    Page<PlanificacionRuta> findAllByActivoTrue(Pageable pageable);
    void delete(PlanificacionRuta planificacion);

    Optional<PlanificacionRuta> findByRequestIdAndActivoTrue(String requestId);
}
