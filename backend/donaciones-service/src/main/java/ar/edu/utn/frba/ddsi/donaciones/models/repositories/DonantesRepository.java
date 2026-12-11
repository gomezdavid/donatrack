package ar.edu.utn.frba.ddsi.donaciones.models.repositories;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import org.springframework.data.domain.Pageable;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DonantesRepository extends JpaRepository<Donante, Long>, JpaSpecificationExecutor<Donante> {
    Page<Donante> findAllByActivoTrue(Pageable pageable);

    Optional<Donante> findByIdAndActivoTrue(Long id);


    Page<Donante> findAllByUltimaDonacionRealizadaBefore(LocalDate date, Pageable pageable);

    Optional<Donante> findByMail(String mail);
    List<Donante> findByMailIn(Collection<String> mails);

    // para la vista previa del importador alcanza con saber que mails ya existen
    @Query("SELECT d.mail FROM Donante d WHERE d.mail IN :mails")
    List<String> findMailsByMailIn(@Param("mails") Collection<String> mails);
}
