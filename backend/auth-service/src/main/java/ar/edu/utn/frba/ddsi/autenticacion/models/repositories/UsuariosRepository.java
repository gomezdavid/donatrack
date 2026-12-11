package ar.edu.utn.frba.ddsi.autenticacion.models.repositories;

import ar.edu.utn.frba.ddsi.autenticacion.models.entities.Usuario;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;


public interface UsuariosRepository extends JpaRepository<Usuario, Long>, JpaSpecificationExecutor<Usuario> {
    Optional<Usuario> findByIdAndActivoTrue(Long id);
    boolean existsByUsernameAndActivoTrue(String username);
    Optional<Usuario> findByUsernameAndActivoTrue(String username);
    boolean existsByRolAndActivoTrue(Rol rol);
}
