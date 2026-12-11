package ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;

public interface NecesidadesRepository extends JpaRepository<Necesidad, Long>, JpaSpecificationExecutor<Necesidad> {

    @EntityGraph(attributePaths = {"beneficiario"})
    @Query("""
        SELECT DISTINCT n FROM Necesidad n
        JOIN n.pedidos p
        WHERE n.activo = true
        AND p.activo = true
        AND n.estado = :estado
        AND p.subCategoria.id IN :subCategoriaIds
        ORDER BY n.fechaAlta
        """)
    Page<Necesidad> findEnProcesoPorSubCategoriaAndEstado(
            @Param("estado") EstadoNecesidad estado,
            @Param("subCategoriaIds") Set<Long> subCategoriaIds,
            Pageable pageable);


    Optional<Necesidad> findByIdAndActivoTrue(Long id);

    @Query("""
        SELECT n FROM Necesidad n
        WHERE n.estado = :estado
        AND n.activo = true
        AND n.fechaFinalizacion IS NOT NULL
        AND n.fechaFinalizacion < :fecha
        """)
    Page<Necesidad> findBeforeFecha(@Param("estado") EstadoNecesidad estado, @Param("fecha") LocalDate fecha, Pageable pageable);

    Page<Necesidad> findByBeneficiarioIdAndActivoTrue(Long beneficiarioId, Pageable pageable);

    Page<Necesidad> findByEstadoAndActivoTrue(EstadoNecesidad estado, Pageable pageable);
}
