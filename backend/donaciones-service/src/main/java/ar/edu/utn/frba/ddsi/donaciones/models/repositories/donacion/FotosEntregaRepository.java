package ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.FotoEntrega;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FotosEntregaRepository extends JpaRepository<FotoEntrega, Long> {
    // en el orden en que se subieron
    List<FotoEntrega> findAllByHistorialSubDonacionIdAndActivoTrueOrderByIdAsc(Long subDonacionId);

    long countByHistorialIdAndActivoTrue(Long historialId);
}
