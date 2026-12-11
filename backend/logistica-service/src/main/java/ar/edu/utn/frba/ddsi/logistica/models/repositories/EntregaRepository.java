package ar.edu.utn.frba.ddsi.logistica.models.repositories;

import ar.edu.utn.frba.ddsi.logistica.dto.filtro.EntregaFiltro;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface EntregaRepository {
    Entrega save(Entrega entrega);

    Optional<Entrega> findById(Long id);

    Optional<Entrega> findByIdAndActivoTrue(Long id);

    Page<Entrega> findAllByActivoTrue(EntregaFiltro filtro, Pageable pageable);

    void delete(Entrega entrega);

    Optional<Entrega> findByDeliveryCodeAndActivoTrue(String deliveryCode);

    Page<Entrega> findAllByActivoTrueAndEstado(Pageable pageable, EstadoEntrega estado);

    List<Entrega> findAllInRuta(List<String> ids);
}
