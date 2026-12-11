package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.BeneficiarioFiltro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public class BeneficiarioSpecifications {

	public static Specification<Beneficiario> from(BeneficiarioFiltro filtro) {
		return Specification
				.where(byName(filtro.nombre()))
				.and(byIds(filtro.ids()))
				.and((root, query, cb) -> cb.isTrue(root.get("activo")));
	}

	private static Specification<Beneficiario> byIds(List<Long> ids) {
		return (root, query, cb) -> {
			if (ids == null)
				return cb.conjunction();
			if (ids.isEmpty())
				return cb.disjunction();
			return root.get("id").in(ids);
		};
	}

	private static Specification<Beneficiario> byName(String q) {
		return (root, query, cb) -> {
				if(q == null || q.isEmpty())
					return cb.conjunction();

				String like = "%" + q.toLowerCase() + "%";
				return cb.or(
						cb.like(cb.lower(root.get("nombre")), like),
						cb.like(cb.lower(root.get("apellido")), like),
						cb.like(cb.lower(root.get("razonSocial")), like),
						cb.like(cb.lower(root.get("documento")), like)
				);
		};
	}
}
