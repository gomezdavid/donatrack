package ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Coincidencia;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;


public interface CoincidenciasRepository extends JpaRepository<Coincidencia, Long> {

    Optional<Coincidencia> findByIdAndActivoTrue(Long id);

    Page<Coincidencia> findByRankingIdAndActivoTrue(Long id, Pageable pageable);
}
