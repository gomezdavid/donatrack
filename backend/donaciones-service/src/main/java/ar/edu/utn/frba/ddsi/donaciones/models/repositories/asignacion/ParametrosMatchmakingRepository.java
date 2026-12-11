package ar.edu.utn.frba.ddsi.donaciones.models.repositories.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ParametrosMatchmakingRepository extends JpaRepository<ParametrosMatchmaking, Long> {

    // hay una sola fila; si no hay ninguna se usan los valores por defecto
    Optional<ParametrosMatchmaking> findFirstByActivoTrueOrderByIdDesc();
}
