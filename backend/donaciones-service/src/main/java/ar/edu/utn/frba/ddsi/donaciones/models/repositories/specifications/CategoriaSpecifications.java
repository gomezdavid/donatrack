package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.dto.filtro.CategoriaFiltro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import org.springframework.data.jpa.domain.Specification;

public class CategoriaSpecifications {

	public static Specification<Categoria> from(CategoriaFiltro filtro) {
		return Specification
				.where(nombreContiene(filtro.nombre()))
				.and((root, query, cb) -> cb.isTrue(root.get("activo")));
	}

	public static Specification<Categoria> nombreContiene(String texto) {
		return (root, query, cb) -> {
			if (texto == null || texto.isBlank())
				return cb.conjunction();

			return cb.like(
					cb.lower(root.get("descripcion")),
					"%" + escapeLike(texto.trim().toLowerCase()) + "%"
			);
		};
	}

	private static String escapeLike(String s) {
		return s.replace("\\", "\\\\")
				.replace("%", "\\%")
				.replace("_", "\\_");
	}
}
