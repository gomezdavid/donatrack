package ar.edu.utn.frba.ddsi.webclient.services;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.ParametrosMatchmakingRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion.ParametrosMatchmakingResponse;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// pesos y factor de los algoritmos de matchmaking: los guarda donaciones y solo los toca el admin
@Service
@RequiredArgsConstructor
public class ParametrosMatchmakingService {
    private static final Pattern MENSAJE = Pattern.compile("\"message\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"");

    private final ClientApiCaller clientApiCaller;

    @Value("${donaciones.service.url}")
    private String donacionesUrl;

    public ParametrosMatchmakingResponse obtener() {
        return clientApiCaller.get(uri(), ParametrosMatchmakingResponse.class);
    }

    public ParametrosMatchmakingResponse actualizar(ParametrosMatchmakingRequest request) {
        return clientApiCaller.put(uri(), request, ParametrosMatchmakingResponse.class);
    }

    // el caller deja el body crudo en el mensaje; de ahi sacamos el motivo que explica donaciones
    // (ej: "los pesos a1, a2 y a3 tienen que sumar 1 y suman 1.200")
    public String motivo(Exception e) {
        String texto = e.getMessage() == null ? "" : e.getMessage();
        Matcher m = MENSAJE.matcher(texto);
        return m.find() ? m.group(1).replace("\\\"", "\"") : null;
    }

    private URI uri() {
        return UriComponentsBuilder.fromUriString(donacionesUrl)
                .path("/asignaciones/parametros")
                .build().toUri();
    }
}
