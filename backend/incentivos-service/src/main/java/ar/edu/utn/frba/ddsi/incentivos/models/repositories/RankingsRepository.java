package ar.edu.utn.frba.ddsi.incentivos.models.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas.Ranking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

public interface RankingsRepository extends JpaRepository<Ranking, Long> {

    Optional<Ranking> findByPeriodo(YearMonth periodo);

    List<Ranking> findAllByPeriodo(YearMonth periodo);

    Page<Ranking> findAllByOrderByPeriodoDesc(Pageable pageable);

    @Query("select distinct r.periodo from Ranking r order by r.periodo desc")
    List<YearMonth> findPeriodos();
}
