package ar.edu.utn.frba.ddsi.notificaciones.models.repositories;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Evento.EventoProcesado;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventosProcesadosRepository extends JpaRepository<EventoProcesado, String> {
}
