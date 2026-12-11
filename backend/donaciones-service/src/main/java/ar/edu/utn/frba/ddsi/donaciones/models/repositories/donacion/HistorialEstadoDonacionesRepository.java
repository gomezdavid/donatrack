package ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.HistorialEstadoDonacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface HistorialEstadoDonacionesRepository extends JpaRepository<HistorialEstadoDonacion, Long> {
    Page<HistorialEstadoDonacion> findAllBySubDonacionIdAndActivoTrue(Long id, Pageable pageable);
    Optional<HistorialEstadoDonacion> findFirstBySubDonacionIdAndActivoTrueOrderByFechaAltaDesc(Long id);
    Optional<HistorialEstadoDonacion> findByIdAndActivoTrue(Long id);
}