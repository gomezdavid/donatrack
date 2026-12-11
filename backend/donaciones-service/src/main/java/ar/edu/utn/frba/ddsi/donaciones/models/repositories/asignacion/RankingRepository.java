package ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.Set;


public interface RankingRepository extends JpaRepository<Ranking, Long> {

    Optional<Ranking> findFirstBySubDonacionIdAndActivoTrueOrderByFechaAltaDesc(Long id);

    Page<Ranking> findAllBySubDonacion_EstadoAndActivoTrue(EstadoDonacion estado, Pageable pageable);

    @Modifying
    @Query("UPDATE Ranking r SET r.activo = false WHERE r.subDonacion.id IN :ids AND r.activo = true")
    void desactivarPorSubDonacionIds(@Param("ids") Set<Long> ids);
}
