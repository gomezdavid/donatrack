package ar.edu.utn.frba.ddsi.donaciones.models.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaRepository;


public interface BeneficiariosRepository extends JpaRepository<Beneficiario, Long> {
	Page<Beneficiario> findAll(Specification<Beneficiario> filtro, Pageable pageable);

	boolean existsByIdAndActivoTrue(Long id);

	Page<Beneficiario> findAllByActivoTrue(Pageable pageable);
}
