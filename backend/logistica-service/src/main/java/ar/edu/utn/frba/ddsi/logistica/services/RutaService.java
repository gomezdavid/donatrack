package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.RouteResultDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.WebhookPayload;
import org.springframework.data.domain.Pageable;

public interface RutaService {
    Pagina<RutaResponse> findAll(Pageable pageable);
    RutaResponse findById(Long id);

    void iniciarRecorrido(Long id);
    void finalizarRecorrido(Long id);

    void procesarRutas(WebhookPayload payload);

    void crearRuta(RouteResultDTO routeResult);
}
