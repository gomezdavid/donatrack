package ar.edu.utn.frba.ddsi.incentivos.models.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.ProgresoMision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ProgresosMisionRepository extends JpaRepository<ProgresoMision, Long> {

    interface MisionesPorDonante {
        Long getDonanteId();
        Long getCantidad();
    }

    // misiones que cada donante completo entre desde (inclusive) y hasta (exclusive).
    // se resuelve en la base: con la migracion masiva hay miles de donantes y no conviene traerlos a todos
    @Query("select p.donante.id as donanteId, count(p) as cantidad from ProgresoMision p " +
           "where p.fechaCompletado >= :desde and p.fechaCompletado < :hasta " +
           "group by p.donante.id")
    List<MisionesPorDonante> contarCompletadasEntre(
            @Param("desde") LocalDateTime desde,
            @Param("hasta") LocalDateTime hasta
    );
}
