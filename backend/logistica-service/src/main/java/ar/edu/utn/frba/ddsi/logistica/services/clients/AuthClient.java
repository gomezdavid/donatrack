package ar.edu.utn.frba.ddsi.logistica.services.clients;

import ar.edu.utn.frba.ddsi.commons.auth.clients.PrivateServerApiCaller;
import ar.edu.utn.frba.ddsi.logistica.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.logistica.exceptions.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.net.URI;

@Component
@RequiredArgsConstructor
public class AuthClient {
    private final PrivateServerApiCaller caller;

    @Value("${auth.service.url:http://localhost:8085}")
    private String baseUrl;

    public void validarUsuarioExiste(Long usuarioId) {
        try {
            caller.get(URI.create(baseUrl + "/usuarios/" + usuarioId), UsuarioResponse.class);
        } catch (RuntimeException e) {
            if (e instanceof ar.edu.utn.frba.ddsi.commons.exceptions.ResourceNotFoundException)
                throw new ResourceNotFoundException("El usuario indicado no existe");
            throw e;
        }
    }
}
