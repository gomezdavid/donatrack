package ar.edu.utn.frba.ddsi.donaciones.controllers.graphql;

import ar.edu.utn.frba.ddsi.commons.auth.dto.UserAuthDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.DonacionGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.NecesidadGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubDonacionGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.SubDonacionSpecifications;
import graphql.GraphQLContext;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Set;
import java.util.stream.Collectors;

// que puede ver el usuario del token en las consultas graphql. Son las mismas reglas que los
// @PreAuthorize de la API REST: admin y servicios ven todo, el donante solo lo suyo y la entidad
// beneficiaria solo lo que tiene asignado. Se calcula una vez por request y se guarda en el
// GraphQLContext, asi los lotes (que pueden correr en otro hilo) usan el mismo alcance
public record AlcanceConsulta(boolean total, Long donanteId, Long beneficiarioId) {

    private static final String CLAVE = AlcanceConsulta.class.getName();

    public static AlcanceConsulta de(GraphQLContext contexto) {
        AlcanceConsulta guardado = contexto.get(CLAVE);
        if (guardado != null) return guardado;

        AlcanceConsulta alcance = delUsuarioActual();
        contexto.put(CLAVE, alcance);
        return alcance;
    }

    static AlcanceConsulta delUsuarioActual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated())
            throw new AccessDeniedException("Se requiere autenticación para consultar donaciones.");

        Set<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());
        Long usuarioId = auth.getPrincipal() instanceof UserAuthDTO principal ? principal.id() : null;

        if (roles.contains("ROLE_ADMINISTRADOR") || roles.contains("ROLE_SERVICIO"))
            return new AlcanceConsulta(true, null, null);
        if (usuarioId != null && roles.contains("ROLE_DONANTE"))
            return new AlcanceConsulta(false, usuarioId, null);
        if (usuarioId != null && roles.contains("ROLE_BENEFICIARIO"))
            return new AlcanceConsulta(false, null, usuarioId);
        // conductor u otro rol: solo puede ver necesidades (como en GET /necesidades)
        return new AlcanceConsulta(false, null, null);
    }

    private boolean esDonante() {
        return donanteId != null;
    }

    private boolean esBeneficiario() {
        return beneficiarioId != null;
    }

    // subdonaciones: si el filtro pide las de otro usuario se rechaza (igual que GET
    // /donaciones/subdonaciones); si no dice nada se acota al usuario del token
    public SubDonacionGraphQLFilter acotar(SubDonacionGraphQLFilter filtro) {
        if (total) return filtro;
        if (esDonante()) {
            if (filtro.donanteId() != null && !donanteId.equals(filtro.donanteId()))
                throw new AccessDeniedException("Solo podés consultar tus propias donaciones.");
            return filtro.conDonante(donanteId);
        }
        if (esBeneficiario()) {
            if (filtro.beneficiarioId() != null && !beneficiarioId.equals(filtro.beneficiarioId()))
                throw new AccessDeniedException("Solo podés consultar las donaciones asignadas a tu entidad.");
            return filtro.conBeneficiario(beneficiarioId);
        }
        throw new AccessDeniedException("Tu rol no puede consultar donaciones.");
    }

    // donaciones: en REST es solo del admin; en graphql el donante ve las suyas
    public DonacionGraphQLFilter acotar(DonacionGraphQLFilter filtro) {
        if (total) return filtro;
        if (esDonante()) {
            if (filtro.donanteId() != null && !donanteId.equals(filtro.donanteId()))
                throw new AccessDeniedException("Solo podés consultar tus propias donaciones.");
            return new DonacionGraphQLFilter(filtro.ids(), donanteId, filtro.fechaDesde(), filtro.fechaHasta(),
                    filtro.estadoSubDonacion(), filtro.texto());
        }
        throw new AccessDeniedException("Tu rol no puede consultar donaciones.");
    }

    // necesidades: cualquier usuario logueado las ve (GET /necesidades), salvo la entidad
    // beneficiaria que solo ve las propias
    public NecesidadGraphQLFilter acotar(NecesidadGraphQLFilter filtro) {
        if (!esBeneficiario()) return filtro;
        if (filtro.beneficiarioId() != null && !beneficiarioId.equals(filtro.beneficiarioId()))
            throw new AccessDeniedException("Solo podés consultar las necesidades de tu entidad.");
        return filtro.conBeneficiario(beneficiarioId);
    }

    // subdonaciones anidadas (en una donacion o en un pedido): se filtran con la misma regla,
    // por ejemplo un donante que mira una necesidad no ve lo que donaron otros
    public Specification<SubDonacion> subDonacionesVisibles() {
        if (total) return (root, query, cb) -> null;
        if (esDonante()) return SubDonacionSpecifications.byDonanteId(donanteId);
        if (esBeneficiario()) return SubDonacionSpecifications.byBeneficiarioId(beneficiarioId);
        return (root, query, cb) -> cb.disjunction();
    }
}
