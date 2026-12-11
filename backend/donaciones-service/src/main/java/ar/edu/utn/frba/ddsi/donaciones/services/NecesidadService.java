package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.NecesidadFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NecesidadService {
    Pagina<NecesidadResponse> findAll(NecesidadFiltro filtro, Pageable pageable);

    NecesidadResponse findNecesidadById(Long id, Pageable pageable);

    PedidoResponse findPedidoById(Long id, Pageable pageable);

    NecesidadResponse create(NecesidadRequestCreate request, Pageable pageable);

    NecesidadResponse update(Long id, NecesidadRequestUpdate request, Pageable pageable);

    PedidoResponse updatePedido(Long id, PedidoRequestUpdate request, Pageable pageable);

    PedidoResponse asignarSubDonacion(Long id, AsignacionPedidoRequest request, Pageable pageable);

    PedidoResponse eliminarSubDonacion(Long id1, Long id2, Pageable pageable);

    void reiniciarVencidas();

	List<EstadoNecesidad> findAllEstados();
}
