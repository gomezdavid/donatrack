package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionCreateRequest;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionUpdateRequest;
import org.springframework.data.domain.Pageable;

public interface CamionService {
    CamionResponse create(CamionCreateRequest camion);

    Pagina<CamionResponse> findAll(Pageable pageable);

    CamionResponse findById(Long id);

    CamionResponse update(Long id, CamionUpdateRequest camion);

    void delete(Long id);
}
