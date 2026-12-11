package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.DestacadosResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.InsigniasResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.PerfilPublicoResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos.VisibilidadInsigniaRequest;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;

// visibilidad de las insignias (con el token del donante) y lo que se muestra en las paginas
// publicas (con el token de servicio, ahi no hay nadie logueado)
@Service
@RequiredArgsConstructor
public class InsigniasService {
    private final ClientApiCaller clientApiCaller;
    private final ServerApiCaller serverApiCaller;

    @Value("${incentivos.service.url}")
    private String incentivosUrl;

    public InsigniasResponse cambiarVisibilidad(Long donanteId, Long insigniaId, boolean visible) {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/incentivos/{id}/insignias/{insigniaId}/visibilidad")
                .buildAndExpand(donanteId, insigniaId)
                .toUri();
        return clientApiCaller.put(uri, new VisibilidadInsigniaRequest(visible), InsigniasResponse.class);
    }

    public PerfilPublicoResponse findPerfilPublico(Long donanteId) {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/publico/donantes/{id}")
                .buildAndExpand(donanteId)
                .toUri();
        return serverApiCaller.get(uri, PerfilPublicoResponse.class);
    }

    public DestacadosResponse findDestacados() {
        URI uri = UriComponentsBuilder.fromUriString(incentivosUrl)
                .path("/incentivos-service/publico/destacados")
                .build().toUri();
        return serverApiCaller.get(uri, DestacadosResponse.class);
    }
}
