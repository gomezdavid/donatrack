package ar.edu.utn.frba.ddsi.autenticacion.models.repositories;

import ar.edu.utn.frba.ddsi.autenticacion.dto.filtro.UsuarioFiltro;
import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import org.springframework.data.jpa.domain.Specification;

import java.util.List;

public class UsuarioSpecification {

	public static Specification<Usuario> from(UsuarioFiltro filtro) {
		return Specification
				.where(byIds(filtro.ids()))
				.and(byUsername(filtro.username()))
				.and((root, query, cb) -> cb.isTrue(root.get("activo")));
	}

	private static Specification<Usuario> byIds(List<Long> ids) {
		return (root, query, cb) -> {
			if (ids == null)
				return cb.conjunction();
			if (ids.isEmpty())
				return cb.disjunction();
			return root.get("id").in(ids);
		};
	}

	private static Specification<Usuario> byUsername(String username) {
		return (root, query, cb) -> {
			if (username == null || username.isBlank())
				return cb.conjunction();
			return cb.equal(root.get("username"), username);
		};
	}
}
