package ar.edu.utn.frba.ddsi.logistica.models.repositories;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;

import java.util.List;
import java.util.Optional;

public interface UbicacionRepository {
    UbicacionCamion save(UbicacionCamion ubicacion);
    Optional<UbicacionCamion> findUltimaUbicacion(Camion camion);
    List<UbicacionCamion> findAllByCamion(Camion camion);
}
