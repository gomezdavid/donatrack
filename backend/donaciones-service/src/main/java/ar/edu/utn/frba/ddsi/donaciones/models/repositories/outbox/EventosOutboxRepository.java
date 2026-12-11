package ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EstadoEventoOutbox;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox.EventoOutbox;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface EventosOutboxRepository extends JpaRepository<EventoOutbox, Long> {

    // SELECT ... FOR UPDATE SKIP LOCKED (lock timeout -2): si corren dos instancias del servicio
    // cada una se lleva filas distintas y ninguna se queda esperando a la otra. el lock dura hasta el commit
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "-2"))
    @Query("SELECT e FROM EventoOutbox e WHERE e.estado = :estado AND e.proximoIntento <= :ahora ORDER BY e.id")
    List<EventoOutbox> tomarPendientes(@Param("estado") EstadoEventoOutbox estado,
                                       @Param("ahora") LocalDateTime ahora,
                                       Pageable pageable);

    // sin lock: tambien ve los que tiene tomados otra instancia y los que esperan su reintento
    @Query("SELECT new ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox.PendienteOutbox(e.agregado, e.id) " +
           "FROM EventoOutbox e WHERE e.estado = :estado AND e.agregado IN :agregados AND e.id <= :hastaId")
    List<PendienteOutbox> findPendientesDeAgregados(@Param("estado") EstadoEventoOutbox estado,
                                                    @Param("agregados") Collection<String> agregados,
                                                    @Param("hastaId") Long hastaId);

    long countByEstado(EstadoEventoOutbox estado);

    @Modifying
    @Query("DELETE FROM EventoOutbox e WHERE e.estado = :estado AND e.fechaEnvio < :limite")
    int borrarEnviadosAntesDe(@Param("estado") EstadoEventoOutbox estado, @Param("limite") LocalDateTime limite);
}
