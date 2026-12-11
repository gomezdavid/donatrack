package ar.edu.utn.frba.ddsi.incentivos.models.repositories;

import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DonantesRepository extends JpaRepository<Donante, Long> {
}
