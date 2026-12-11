package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.SubCategoriaFiltro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import org.springframework.data.jpa.domain.Specification;

public class SubCategoriaSpecifications {

	public static Specification<SubCategoria> from(SubCategoriaFiltro filtro) {
		return Specification
				.where(nombreContiene(filtro.nombre()))
				.and(deCategoria(filtro.catId()))
				.and((root, query, cb) -> cb.isTrue(root.get("activo")));
	}

	public static Specification<SubCategoria> nombreContiene(String texto) {
		return (root, query, cb) -> {
			if (texto == null || texto.isBlank())
				return cb.conjunction();

			return cb.like(
					cb.lower(root.get("descripcion")),
					"%" + escapeLike(texto.trim().toLowerCase()) + "%"
			);
		};
	}

	public static Specification<SubCategoria> deCategoria(Long catId) {
		return (root, query, cb) -> {
			if (catId == null)
				return cb.conjunction();

			return cb.equal(root.get("categoria").get("id"), catId);
		};
	}

	private static String escapeLike(String s) {
		return s.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
	}
}
