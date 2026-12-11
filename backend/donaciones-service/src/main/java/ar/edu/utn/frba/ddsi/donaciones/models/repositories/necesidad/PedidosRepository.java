package ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidosRepository extends JpaRepository<Pedido, Long> {
    Page<Pedido> findAllByNecesidadIdAndActivoTrue(Long id, Pageable pageable);
}
