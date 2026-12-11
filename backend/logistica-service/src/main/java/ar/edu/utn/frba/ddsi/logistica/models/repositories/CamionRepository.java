package ar.edu.utn.frba.ddsi.logistica.models.repositories;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface CamionRepository {
    Camion save(Camion camion);
    Optional<Camion> findByIdAndActivoTrue(Long id);
    Optional<Camion> findByUsuarioIdAndActivoTrue(Long usuarioId);
    Page<Camion> findAllByActivoTrue(Pageable pageable);
    void delete(Long id);
    Optional<Camion> findByPatenteAndActivoTrue(String patente);

    Page<Camion> findAllByActivoTrueAndEstado(Pageable pageable, EstadoCamion estado);

    List<Camion> findAllByIdInAndActivoTrue(List<Long> ids);
}