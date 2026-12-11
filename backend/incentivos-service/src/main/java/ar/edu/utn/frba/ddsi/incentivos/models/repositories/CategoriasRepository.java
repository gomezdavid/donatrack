package ar.edu.utn.frba.ddsi.incentivos.models.repositories;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.DefinicionCategoria;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CategoriasRepository extends JpaRepository<DefinicionCategoria, Long> {
    // en orden de alta: Colaborador, Sostenedor, Transformador
    List<DefinicionCategoria> findAllByOrderByIdAsc();
}
