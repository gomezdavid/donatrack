package ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SubDonacionesRepository extends JpaRepository<SubDonacion, Long>, JpaSpecificationExecutor<SubDonacion> {

    Page<SubDonacion> findAllByEstadoAndActivoTrue(EstadoDonacion estado, Pageable pageable);

    Page<SubDonacion> findAllByPedidoIdAndActivoTrue(Long id, Pageable pageable);

    @EntityGraph(attributePaths = {"pedido.necesidad", "donacion.donante"})
    @Query("""
        SELECT s FROM SubDonacion s
            WHERE s.estado = ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion.Asignado
              AND s.activo = true
    """)
    Page<SubDonacion> findAllByEstadoAsignadoAndActivoTrue(Pageable pageable);


    Page<SubDonacion> findAllByActivoTrue(Specification<SubDonacion> specification, Pageable pageable);

    Page<SubDonacion> findAllByDonacionIdAndActivoTrue(Long id, Pageable pageable);

    Optional<SubDonacion> findByIdAndActivoTrue(Long id);

    @Query("""
        SELECT sd FROM SubDonacion sd
        WHERE (
                sd.donacion.donante.id       = :donanteId OR
                sd.donacion.representante.id = :donanteId
            )
        AND sd.activo = true
        """)
    Page<SubDonacion> findByDonanteIdOrRepresentanteIdAndActivoTrue(@Param("donanteId") Long donanteId, Pageable pageable);
}
