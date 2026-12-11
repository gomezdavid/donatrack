package ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface SubCategoriasRepository extends JpaRepository<SubCategoria, Long>, JpaSpecificationExecutor<SubCategoria> {

    Page<SubCategoria> findByCategoriaIdAndActivoTrue(Long categoriaId, Pageable pageable);

    Optional<SubCategoria> findByIdAndActivoTrue(Long id);


    @EntityGraph(attributePaths = {"categoria"})
    List<SubCategoria> findAllByIdInAndActivoTrue(Set<Long> ids);

}
