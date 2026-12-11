package ar.edu.utn.frba.ddsi.logistica.models.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface RutaRepository {
    Ruta save(Ruta ruta);
    Optional<Ruta> findByIdAndActivoTrue(Long id);
    Page<Ruta> findAllByActivoTrue(Pageable pageable);
    void delete(Ruta ruta);

    // rutas planificadas o en curso del camion (las completadas no, que son el historial)
    List<Ruta> findNoCompletadasByCamion(Camion camion);
}
