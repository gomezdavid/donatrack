package ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import org.springframework.data.jpa.domain.Specification;

public class DonanteSpecifications {

    public static Specification<Donante> buscar(String q) {
        String like = "%" + q.toLowerCase() + "%";
        return (root, query, cb) ->
                cb.and(
                        cb.isTrue(root.get("activo")),
                        cb.or(
                                cb.like(cb.lower(root.get("nombre")), like),
                                cb.like(cb.lower(root.get("apellido")), like),
                                cb.like(cb.lower(root.get("razonSocial")), like),
                                cb.like(cb.lower(root.get("documento")), like)
                        )
                );
    }
}
