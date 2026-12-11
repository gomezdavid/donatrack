package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteCreateRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.EventoDonacionRequest;
import ar.edu.utn.frba.ddsi.incentivos.dto.Pagina;
import org.springframework.data.domain.Page;

import org.springframework.data.domain.Pageable;

public interface DonanteService {
    DonanteResponse crearDonante(DonanteCreateRequest req);

    Page<DonanteResponse> listarDonantes(Pageable pageable);

    void registrarEventoDonacion(Long id, EventoDonacionRequest evento);
}
