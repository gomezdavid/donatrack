package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.NecesidadFiltro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class NecesidadSpecifications {

	public static Specification<Necesidad> from(NecesidadFiltro filtro) {
		return Specification
				.where(byIds(filtro.ids()))
				.and(bySubCategoriaId(filtro.subCategoriaId()))
				.and(byBeneficiarioId(filtro.beneficiarioId()))
				.and(byFechaInicio(filtro.fechaInicio()))
				.and(byEstado(filtro.estado()))
				.and(byRecurrente(filtro.recurrente()))
				.and(byDescripcion(filtro.descripcion()))
				.and((root, query, cb) -> cb.isTrue(root.get("activo")));
	}

	private static Specification<Necesidad> byDescripcion(String descripcion) {
		return (root, query, cb) -> {
			if (descripcion == null || descripcion.isBlank())
				return cb.conjunction();

			return cb.like(
					cb.lower(root.get("descripcion")),
					"%" + escapeLike(descripcion.trim().toLowerCase()) + "%"
			);
		};
	}

	private static Specification<Necesidad> byIds(List<Long> ids) {
		return (root, query, cb) -> {
			if (ids == null)
				return cb.conjunction();
			if (ids.isEmpty())
				return cb.disjunction();
			return root.get("id").in(ids);
		};
	}

	// At least one Pedido of the Necesidad has this subCategoria
	private static Specification<Necesidad> bySubCategoriaId(Long subCategoriaId) {
		return (root, query, cb) -> {
			if (subCategoriaId == null)
				return cb.conjunction();

			Subquery<Long> sub = query.subquery(Long.class);
			Root<Pedido> pedido = sub.from(Pedido.class);
			sub.select(cb.literal(1L))
					.where(
							cb.equal(pedido.get("necesidad"), root),
							cb.equal(pedido.get("subCategoria").get("id"), subCategoriaId)
					);

			return cb.exists(sub);
		};
	}

	private static Specification<Necesidad> byBeneficiarioId(Long beneficiarioId) {
		return (root, query, cb) -> {
			if (beneficiarioId == null)
				return cb.conjunction();
			return cb.equal(root.get("beneficiario").get("id"), beneficiarioId);
		};
	}

	private static Specification<Necesidad> byEstado(EstadoNecesidad estado) {
		return (root, query, cb) -> {
			if (estado == null)
				return cb.conjunction();
			return cb.equal(root.get("estado"), estado);
		};
	}

	// Necesidades created on or after the given date (from 00:00)
	private static Specification<Necesidad> byFechaInicio(LocalDate fechaInicio) {
		return (root, query, cb) -> {
			if (fechaInicio == null)
				return cb.conjunction();
			return cb.greaterThanOrEqualTo(
					root.<LocalDateTime>get("fechaAlta"),
					fechaInicio.atStartOfDay());
		};
	}

	private static Specification<Necesidad> byRecurrente(Boolean recurrente) {
		return (root, query, cb) -> {
			if (recurrente == null)
				return cb.conjunction();
			return recurrente
					? cb.isNotNull(root.get("fechaFinalizacion"))
					: cb.isNull(root.get("fechaFinalizacion"));
		};
	}


	private static String escapeLike(String s) {
		return s.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
	}
}