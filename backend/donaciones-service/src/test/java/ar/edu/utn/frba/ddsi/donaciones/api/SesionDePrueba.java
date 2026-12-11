package ar.edu.utn.frba.ddsi.donaciones.api;

import ar.edu.utn.frba.ddsi.commons.auth.dto.UserAuthDTO;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

// los controllers tienen @PreAuthorize: los tests de la API corren como un administrador
// logueado, con el mismo principal que arma JwtAuthFilter a partir del token
public class SesionDePrueba {
    private SesionDePrueba() {}

    public static void comoAdministrador() {
        var auth = new UsernamePasswordAuthenticationToken(
                new UserAuthDTO(1L, "admin_test"), null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMINISTRADOR")));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    public static void cerrar() {
        SecurityContextHolder.clearContext();
    }
}
