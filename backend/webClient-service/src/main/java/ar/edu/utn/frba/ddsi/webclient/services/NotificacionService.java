package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones.NotificacionResponse;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;

// avisos que le mandamos al usuario (asignaciones, entregas, misiones, categoria).
// ademas de salir por mail/whatsapp/sms quedan guardados y los mostramos en el panel
@Service
@RequiredArgsConstructor
public class NotificacionService {

    private static final int TAMANO_PAGINA = 10;

    private final ClientApiCaller clientApiCaller;

    @Value("${notificaciones.service.url}")
    private String notificacionesUrl;

    public Pagina<NotificacionResponse> misNotificaciones(Long usuarioId, int pagina) {
        int pag = Math.max(0, pagina);
        URI uri = UriComponentsBuilder.fromUriString(notificacionesUrl)
                .path("/notificaciones")
                .queryParam("destinatarioId", usuarioId)
                .queryParam("page", pag)
                .queryParam("size", TAMANO_PAGINA)
                .build().toUri();
        Pagina<NotificacionResponse> resp = clientApiCaller.get(uri,
                new ParameterizedTypeReference<Pagina<NotificacionResponse>>() {});
        if (resp == null || resp.elementos() == null) throw new IllegalStateException("La respuesta de notificaciones está vacía.");
        return resp;
    }
}
