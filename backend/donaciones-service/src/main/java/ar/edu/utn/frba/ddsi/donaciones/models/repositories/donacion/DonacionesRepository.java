package ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface DonacionesRepository extends JpaRepository<Donacion, Long>, JpaSpecificationExecutor<Donacion> {

    @EntityGraph(attributePaths = {"donante", "representante"})
    Page<Donacion> findAllByActivoTrue(Specification<Donacion> specification, Pageable pageable);

    Optional<Donacion> findByIdAndActivoTrue(Long id);
}
