package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.seguimiento.SeguimientoCamionResponse;
import org.springframework.data.domain.Pageable;

public interface SeguimientoService {
    Pagina<SeguimientoCamionResponse> seguimientoCamiones(Pageable pageable);
}
