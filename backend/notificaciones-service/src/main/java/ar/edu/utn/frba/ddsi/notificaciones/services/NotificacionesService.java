package ar.edu.utn.frba.ddsi.notificaciones.services;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.dto.Pagina;
import org.springframework.data.domain.Pageable;

public interface NotificacionesService {

    NotificacionResponse enviar(NotificacionRequest req);

    void enviarAdmins(String mensaje);

    NotificacionResponse findById(Long id);

    Pagina<NotificacionResponse> findAll(Pageable pageable, Long destinatarioId);
}
