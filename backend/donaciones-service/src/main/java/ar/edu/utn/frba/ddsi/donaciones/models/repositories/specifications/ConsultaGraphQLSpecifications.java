package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.NecesidadFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubDonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.DonacionGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.NecesidadGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubDonacionGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Collection;

// filtros de las consultas graphql. Reusan las specifications de la API REST y suman los
// que solo tiene graphql (texto libre, rangos de fecha, ids de los padres para los lotes)
public class ConsultaGraphQLSpecifications {

    private ConsultaGraphQLSpecifications() {
    }

    /* ── subdonaciones ─────────────────────────────────────── */

    public static Specification<SubDonacion> subDonaciones(SubDonacionGraphQLFilter filtro) {
        SubDonacionFiltro criterios = SubDonacionFiltro.builder()
                .ids(filtro.ids())
                .donanteId(filtro.donanteId())
                .beneficiarioId(filtro.beneficiarioId())
                .necesidadId(filtro.necesidadId())
                .categoriaId(filtro.categoriaId())
                .subCategoriaId(filtro.subCategoriaId())
                .estado(filtro.estado())
                .estados(filtro.estados())
                .fechaInicio(filtro.fechaDesde())
                .fechaFin(filtro.fechaHasta())
                .build();
        return SubDonacionSpecifications.from(criterios)
                .and(deDonacion(filtro.donacionId()))
                .and(textoSubDonacion(filtro.texto()));
    }

    public static Specification<SubDonacion> deDonacion(Long donacionId) {
        return (root, query, cb) -> donacionId == null ? null : cb.equal(root.get("donacion").get("id"), donacionId);
    }

    public static Specification<SubDonacion> deDonaciones(Collection<Long> donacionIds) {
        return (root, query, cb) -> root.get("donacion").get("id").in(donacionIds);
    }

    public static Specification<SubDonacion> dePedidos(Collection<Long> pedidoIds) {
        return (root, query, cb) -> root.get("pedido").get("id").in(pedidoIds);
    }

    public static Specification<SubDonacion> activas() {
        return (root, query, cb) -> cb.isTrue(root.get("activo"));
    }

    // busca en el donante (nombre, apellido o razon social), en la subcategoria y en la descripcion de la donacion
    public static Specification<SubDonacion> textoSubDonacion(String texto) {
        return (root, query, cb) -> {
            if (texto == null || texto.isBlank())
                return null;

            String patron = patron(texto);
            Join<SubDonacion, Donacion> donacion = root.join("donacion", JoinType.LEFT);
            Join<Donacion, Donante> donante = donacion.join("donante", JoinType.LEFT);
            Join<SubDonacion, SubCategoria> subCategoria = root.join("subCategoria", JoinType.LEFT);

            return cb.or(
                    coincideDonante(cb, donante, patron),
                    cb.like(cb.lower(subCategoria.get("descripcion")), patron, '\\'),
                    cb.like(cb.lower(donacion.get("descripcion")), patron, '\\')
            );
        };
    }

    /* ── donaciones ────────────────────────────────────────── */

    public static Specification<Donacion> donaciones(DonacionGraphQLFilter filtro) {
        return Specification.<Donacion>where((root, query, cb) -> cb.isTrue(root.get("activo")))
                .and(idsDonacion(filtro.ids()))
                .and(deDonanteORepresentante(filtro.donanteId()))
                .and((root, query, cb) -> filtro.fechaDesde() == null ? null : cb.greaterThanOrEqualTo(root.get("fecha"), filtro.fechaDesde()))
                .and((root, query, cb) -> filtro.fechaHasta() == null ? null : cb.lessThanOrEqualTo(root.get("fecha"), filtro.fechaHasta()))
                .and(conSubDonacionEn(filtro.estadoSubDonacion()))
                .and(textoDonacion(filtro.texto()));
    }

    public static Specification<Donacion> idsDonacion(Collection<Long> ids) {
        return (root, query, cb) -> {
            if (ids == null) return null;
            if (ids.isEmpty()) return cb.disjunction();
            return root.get("id").in(ids);
        };
    }

    // el donante ve tanto lo que dono como lo que cargo como representante de una organizacion
    public static Specification<Donacion> deDonanteORepresentante(Long donanteId) {
        return (root, query, cb) -> {
            if (donanteId == null) return null;
            Join<Donacion, Donante> representante = root.join("representante", JoinType.LEFT);
            return cb.or(
                    cb.equal(root.get("donante").get("id"), donanteId),
                    cb.equal(representante.get("id"), donanteId)
            );
        };
    }

    // donaciones que tienen al menos una subdonacion en ese estado (subconsulta, asi no se duplican filas)
    private static Specification<Donacion> conSubDonacionEn(EstadoDonacion estado) {
        return (root, query, cb) -> {
            if (estado == null) return null;
            Subquery<Long> sub = query.subquery(Long.class);
            Root<SubDonacion> subDonacion = sub.from(SubDonacion.class);
            sub.select(cb.literal(1L)).where(
                    cb.equal(subDonacion.get("donacion"), root),
                    cb.equal(subDonacion.get("estado"), estado),
                    cb.isTrue(subDonacion.get("activo"))
            );
            return cb.exists(sub);
        };
    }

    private static Specification<Donacion> textoDonacion(String texto) {
        return (root, query, cb) -> {
            if (texto == null || texto.isBlank()) return null;
            String patron = patron(texto);
            Join<Donacion, Donante> donante = root.join("donante", JoinType.LEFT);
            return cb.or(
                    cb.like(cb.lower(root.get("descripcion")), patron, '\\'),
                    coincideDonante(cb, donante, patron)
            );
        };
    }

    /* ── necesidades ───────────────────────────────────────── */

    public static Specification<Necesidad> necesidades(NecesidadGraphQLFilter filtro) {
        NecesidadFiltro criterios = new NecesidadFiltro(
                filtro.ids(),
                filtro.subCategoriaId(),
                filtro.beneficiarioId(),
                filtro.fechaDesde(),
                filtro.estado(),
                filtro.recurrente(),
                filtro.texto()
        );
        return NecesidadSpecifications.from(criterios)
                .and((root, query, cb) -> filtro.fechaHasta() == null ? null
                        : cb.lessThanOrEqualTo(root.<LocalDateTime>get("fechaAlta"), LocalDateTime.of(filtro.fechaHasta(), LocalTime.MAX)));
    }

    public static Specification<Necesidad> idsNecesidad(Collection<Long> ids) {
        return (root, query, cb) -> root.get("id").in(ids);
    }

    /* ── utils ─────────────────────────────────────────────── */

    private static Predicate coincideDonante(CriteriaBuilder cb, From<?, Donante> donante, String patron) {
        Expression<String> nombre = cb.coalesce(donante.<String>get("nombre"), "");
        Expression<String> apellido = cb.coalesce(donante.<String>get("apellido"), "");
        Expression<String> completo = cb.concat(cb.concat(nombre, " "), apellido);
        return cb.or(
                cb.like(cb.lower(completo), patron, '\\'),
                cb.like(cb.lower(donante.<String>get("razonSocial")), patron, '\\')
        );
    }

    private static String patron(String texto) {
        String limpio = texto.trim().toLowerCase()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + limpio + "%";
    }
}
