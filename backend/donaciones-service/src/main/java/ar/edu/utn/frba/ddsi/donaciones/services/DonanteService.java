package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteRequestUpdate;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.RepresentanteRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface DonanteService {

    Pagina<DonanteResponse> findAll(Pageable pageable);

    Pagina<DonanteResponse> findAll(String q, Pageable pageable);

    DonanteResponse findById(Long id);

    DonanteResponse findByUsername(String username);

    DonanteResponse create(DonanteRequestCreate request);

    DonanteResponse update(Long id, DonanteRequestUpdate request);

    void delete(Long id);


    DonanteResponse agregarRepresentante(Long id, RepresentanteRequest request);
    DonanteResponse quitarRepresentante(Long id1, Long id2);

    Pagina<SubDonacionResponse> findSubDonacionesByDonante(Long id, Pageable pageable);

    void notificarInactivos(Long dias);

	List<Rubro> findAllRubros();

    List<TipoOrganizacion> findAllOrganizaciones();
}
