package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada.DonacionAsignadaDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.RecepcionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.filtro.EntregaFiltro;
import org.springframework.data.domain.Pageable;

public interface EntregaService {
    Pagina<EntregaResponse> findAll(EntregaFiltro filtro, Pageable pageable);
    EntregaResponse findById(Long id);

    EntregaResponse create(DonacionAsignadaDTO request);

    void getLastSubDonacionesAsignadas();

    EntregaResponse actualizarEntrega(Long entregaId, ConfirmarEntregaRequest request);

    RecepcionResponse confirmarEntrega(Long entregaId, ConfirmarEntregaRequest request);

    // beneficiarioId es la entidad que responde (null si lo hace un admin o un servicio)
    RecepcionResponse confirmarEntrega(Long entregaId, ConfirmarEntregaRequest request, Long beneficiarioId);
}
