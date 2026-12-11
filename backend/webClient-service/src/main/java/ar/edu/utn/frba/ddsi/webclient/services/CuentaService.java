package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.Map;


@Service
@RequiredArgsConstructor
public class CuentaService {

    private final ClientApiCaller clientApiCaller;

    @Value("${auth.service.url}")
    private String authUrl;

    public void cambiarContrasena(Long usuarioId, String actual, String nueva) {
        URI uri = UriComponentsBuilder.fromUriString(authUrl)
                .path("/usuarios/{id}/contrasena")
                .buildAndExpand(usuarioId)
                .toUri();
        clientApiCaller.put(uri, Map.of("actual", actual, "nueva", nueva), Void.class);
    }
}
