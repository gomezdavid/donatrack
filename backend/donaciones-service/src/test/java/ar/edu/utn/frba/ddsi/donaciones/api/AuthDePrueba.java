package ar.edu.utn.frba.ddsi.donaciones.api;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.services.clients.AuthClient;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

// los usuarios viven en auth-service, que no corre en los tests: el AuthClient se simula.
// Reparte ids nuevos como haria auth y devuelve un usuario para cualquier id (donante y
// entidad tienen el mismo id que su usuario)
public class AuthDePrueba {
    private static final AtomicLong ids = new AtomicLong(1000);

    private AuthDePrueba() {}

    // id que no uso ningun otro test, para guardar donantes y entidades sin pisarse
    public static Long nuevoId() {
        return ids.incrementAndGet();
    }

    public static Usuario usuario(Rol rol) {
        Long id = nuevoId();
        return Usuario.builder().id(id).username("usuario" + id + "@test.com").rol(rol).permisos(new ArrayList<>()).build();
    }

    public static void simular(AuthClient authClient) {
        when(authClient.crearUsuario(any(), any(), any())).thenAnswer(inv -> {
            UsuarioRequest request = inv.getArgument(0);
            List<Permiso> permisos = inv.getArgument(2);
            return new UsuarioResponse(nuevoId(), request.username(), null, inv.getArgument(1), permisos);
        });
        when(authClient.getUsuario(anyLong())).thenAnswer(inv -> respuesta(inv.getArgument(0)));
        when(authClient.getUsuarios(any(), any())).thenAnswer(inv -> {
            List<Long> pedidos = inv.getArgument(0);
            List<UsuarioResponse> usuarios = pedidos.stream().map(AuthDePrueba::respuesta).toList();
            return new Pagina<>(usuarios, 0, usuarios.size(), 1);
        });
    }

    private static UsuarioResponse respuesta(Long id) {
        return new UsuarioResponse(id, "usuario" + id + "@test.com", null, Rol.DONANTE, List.of());
    }
}
