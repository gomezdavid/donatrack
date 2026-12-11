package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubDonacionFiltro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import jakarta.persistence.criteria.*;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class SubDonacionSpecifications {
    // TODO: revisar

    public static Specification<SubDonacion> from(SubDonacionFiltro filtro) {
        return Specification
                .where(byNecesidadId(filtro.necesidadId()))
                .and(byIds(filtro.ids()))
                .and(byCategoriaId(filtro.categoriaId()))
                .and(bySubCategoriaId(filtro.subCategoriaId()))
                .and(byEstado(filtro.estado()))
                .and(byEstados(filtro.estados()))
                .and(byBeneficiarioId(filtro.beneficiarioId()))
                .and(byBeneficiarioIds(filtro.beneficiarioIds()))
                .and(byDonanteId(filtro.donanteId()))
                .and(byFechaInicio(filtro.fechaInicio()))
                .and(byFechaFin(filtro.fechaFin()))
                .and(byDonanteORepresentante(filtro.donanteNombre()))
                .and((root, query, cb) -> cb.isTrue(root.get("activo")));
    }

    private static Specification<SubDonacion> byIds(List<Long> ids) {
        return (root, query, cb) -> {
            if (ids == null)
                return cb.conjunction();
            if (ids.isEmpty())
                return cb.disjunction();
            return root.get("id").in(ids);
        };
    }

    public static Specification<SubDonacion> byDonanteId(Long donanteId) {
        return (root, query, cb) -> donanteId == null ? null : cb.equal(root.get("donacion").get("donante").get("id"), donanteId);
    }

    public static Specification<SubDonacion> byRepresentanteId(Long representanteId) {
        return (root, query, cb) -> representanteId == null ? null : cb.equal(root.get("donacion").get("representante").get("id"), representanteId);
    }

    public static Specification<SubDonacion> byBeneficiarioId(Long id) {
        return (root, query, cb) -> {
            if (id == null)
                return cb.conjunction();

            Join<SubDonacion, Pedido> pedido = root.join("pedido", JoinType.INNER);
            Join<Pedido, Necesidad> necesidad = pedido.join("necesidad", JoinType.INNER);

            return cb.equal(necesidad.get("beneficiario").get("id"), id);
        };
    }

    public static Specification<SubDonacion> byBeneficiarioIds(List<Long> ids) {
        return (root, query, cb) -> {
            if (ids == null)
                return cb.conjunction(); // sin filtro

            if (ids.isEmpty())
                return cb.disjunction(); // ningún resultado

            Join<SubDonacion, Pedido> pedido = root.join("pedido", JoinType.INNER);
            Join<Pedido, Necesidad> necesidad = pedido.join("necesidad", JoinType.INNER);

            return necesidad.get("beneficiario").get("id").in(ids);
        };
    }

    public static Specification<SubDonacion> byNecesidadId(Long id) {
        return (root, query, cb) -> {
            if (id == null)
                return cb.conjunction();

            Join<SubDonacion, Pedido> pedido = root.join("pedido", JoinType.INNER);

            return cb.equal(pedido.get("necesidad").get("id"), id);
        };
    }

    public static Specification<SubDonacion> bySubCategoriaId(Long subCategoriaId) {
        return (root, query, cb) -> subCategoriaId == null ? null : cb.equal(root.get("subCategoria").get("id"), subCategoriaId);
    }

    public static Specification<SubDonacion> byEstado(EstadoDonacion estado) {
        return (root, query, cb) -> estado == null ? null : cb.equal(root.get("estado"), estado);
    }

    public static Specification<SubDonacion> byEstados(List<EstadoDonacion> estados) {
        return (root, query, cb) -> estados == null || estados.isEmpty()
                ? null
                : root.get("estado").in(estados);
    }

    public static Specification<SubDonacion> byFechaInicio(LocalDate fechaInicio) {
        return (root, query, cb) -> fechaInicio == null ? null : cb.greaterThanOrEqualTo(root.get("fechaAlta"), LocalDateTime.of(fechaInicio, LocalTime.MIN));
    }

    public static Specification<SubDonacion> byFechaFin(LocalDate fechaFin) {
        return (root, query, cb) -> fechaFin == null ? null : cb.lessThanOrEqualTo(root.get("fechaAlta"), LocalDateTime.of(fechaFin, LocalTime.MAX));
    }
    public static Specification<SubDonacion> byCategoriaId(Long categoriaId) {
        return (root, query, cb) -> categoriaId == null ? null : cb.equal(root.get("subCategoria").get("categoria").get("id"), categoriaId);
    }

    public static Specification<SubDonacion> byDonanteORepresentante(String texto) {
        return (root, query, cb) -> {
            if (texto == null || texto.isBlank())
                return cb.conjunction();

            String pattern = "%" + escapeLike(texto.trim().toLowerCase()) + "%";

            Join<SubDonacion, Donacion> donacion = root.join("donacion", JoinType.INNER);
            Join<Donacion, Donante> donante = donacion.join("donante", JoinType.LEFT);
            Join<Donacion, Donante> representante = donacion.join("representante", JoinType.LEFT);

            return cb.or(
                    matches(cb, donante, pattern),
                    matches(cb, representante, pattern)
            );
        };
    }

    private static Predicate matches(CriteriaBuilder cb, From<?, ?> from, String pattern) {
        Expression<String> nombre = cb.coalesce(from.<String>get("nombre"), "");
        Expression<String> apellido = cb.coalesce(from.<String>get("apellido"), "");
        Expression<String> nombreCompleto = cb.concat(cb.concat(nombre, " "), apellido);

        return cb.or(
                cb.like(cb.lower(from.<String>get("nombre")), pattern, '\\'),
                cb.like(cb.lower(from.<String>get("apellido")), pattern, '\\'),
                cb.like(cb.lower(from.<String>get("razonSocial")), pattern, '\\'),
                cb.like(cb.lower(nombreCompleto), pattern, '\\')
        );
    }

    private static String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
