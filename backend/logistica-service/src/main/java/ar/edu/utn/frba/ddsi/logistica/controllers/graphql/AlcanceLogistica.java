package ar.edu.utn.frba.ddsi.logistica.controllers.graphql;

import ar.edu.utn.frba.ddsi.commons.auth.dto.UserAuthDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaGraphQLFilter;
import graphql.GraphQLContext;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// que puede ver el usuario del token en el graphql de logistica, con las reglas de la API REST:
// admin y servicios todo; el donante y la entidad sus entregas; el chofer las entregas y rutas
// de su camion. Se calcula una vez por request y queda en el GraphQLContext
public record AlcanceLogistica(boolean total, Long donanteId, Long beneficiarioId, boolean conductor, Long camionId) {

    private static final String CLAVE = AlcanceLogistica.class.getName();

    // camionDelChofer: usuarioId -> id del camion que maneja (si tiene uno)
    public static AlcanceLogistica de(GraphQLContext contexto, Function<Long, Optional<Long>> camionDelChofer) {
        AlcanceLogistica guardado = contexto.get(CLAVE);
        if (guardado != null) return guardado;

        AlcanceLogistica alcance = delUsuarioActual(camionDelChofer);
        contexto.put(CLAVE, alcance);
        return alcance;
    }

    private static AlcanceLogistica delUsuarioActual(Function<Long, Optional<Long>> camionDelChofer) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated())
            throw new AccessDeniedException("Se requiere autenticación para consultar logística.");

        Set<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        Long usuarioId = auth.getPrincipal() instanceof UserAuthDTO principal ? principal.id() : null;

        if (roles.contains("ROLE_ADMINISTRADOR") || roles.contains("ROLE_SERVICIO"))
            return new AlcanceLogistica(true, null, null, false, null);
        if (usuarioId != null && roles.contains("ROLE_CONDUCTOR"))
            return new AlcanceLogistica(false, null, null, true, camionDelChofer.apply(usuarioId).orElse(null));
        if (usuarioId != null && roles.contains("ROLE_DONANTE"))
            return new AlcanceLogistica(false, usuarioId, null, false, null);
        if (usuarioId != null && roles.contains("ROLE_BENEFICIARIO"))
            return new AlcanceLogistica(false, null, usuarioId, false, null);
        return new AlcanceLogistica(false, null, null, false, null);
    }

    // vacio = el usuario no puede ver ninguna (un chofer sin camion asignado)
    public Optional<EntregaGraphQLFilter> acotar(EntregaGraphQLFilter filtro) {
        if (total) return Optional.of(filtro);
        if (conductor) {
            if (camionId == null) return Optional.empty();
            if (filtro.camionId() != null && !camionId.equals(filtro.camionId()))
                throw new AccessDeniedException("Solo podés consultar las entregas de tu camión.");
            return Optional.of(filtro.conCamion(camionId));
        }
        if (donanteId != null) {
            if (filtro.donanteId() != null && !donanteId.equals(filtro.donanteId()))
                throw new AccessDeniedException("Solo podés consultar las entregas de tus donaciones.");
            return Optional.of(filtro.conDonante(donanteId));
        }
        if (beneficiarioId != null) {
            if (filtro.beneficiarioId() != null && !beneficiarioId.equals(filtro.beneficiarioId()))
                throw new AccessDeniedException("Solo podés consultar las entregas de tu entidad.");
            return Optional.of(filtro.conBeneficiario(beneficiarioId));
        }
        throw new AccessDeniedException("Tu rol no puede consultar entregas.");
    }

    // rutas: en REST son del chofer (ReglasAcceso.CHOFER), el resto no las ve
    public Optional<RutaGraphQLFilter> acotar(RutaGraphQLFilter filtro) {
        if (total) return Optional.of(filtro);
        if (conductor) {
            if (camionId == null) return Optional.empty();
            if (filtro.camionId() != null && !camionId.equals(filtro.camionId()))
                throw new AccessDeniedException("Solo podés consultar las rutas de tu camión.");
            return Optional.of(filtro.conCamion(camionId));
        }
        throw new AccessDeniedException("Tu rol no puede consultar rutas.");
    }
}
