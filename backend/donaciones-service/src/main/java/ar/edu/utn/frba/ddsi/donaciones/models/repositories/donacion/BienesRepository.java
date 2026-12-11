package ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Bien;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BienesRepository extends JpaRepository<Bien, Long> {
    Page<Bien> findAllBySubDonacionIdAndActivoTrue(Long id, Pageable pageable);

    @EntityGraph(attributePaths = {"subDonacion"})
    Optional<Bien> findByIdAndActivoTrue(Long id);

    Optional<Bien> findFirstBySubDonacionIdAndActivoTrueAndMediaIdIsNotNullAndMediaIdNotOrderByIdAsc(
            Long subDonacionId, String vacio);

    default Optional<Bien> findPrimeroConMedia(Long subDonacionId) {
        return findFirstBySubDonacionIdAndActivoTrueAndMediaIdIsNotNullAndMediaIdNotOrderByIdAsc(subDonacionId, "");
    }

    @Query("SELECT b.subDonacion.id, MIN(b.vencimiento) FROM Bien b WHERE b.activo = true AND b.subDonacion.id IN :ids GROUP BY b.subDonacion.id")
    List<Object[]> findMinVencimientoBySubDonacionIds(@Param("ids") List<Long> ids);
}
