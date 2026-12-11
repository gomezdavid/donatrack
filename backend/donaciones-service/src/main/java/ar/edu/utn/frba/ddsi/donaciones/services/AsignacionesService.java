package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface AsignacionesService {

    Pagina<RankingResponse> findAll(Pageable pageable);

    List<TipoAlgoritmo> getAlgoritmos();

    RankingResponse findBySubDonacionId(Long donacionId, Pageable pageable);

    RankingResponse realizarMatchmakingEspecifico(Long id, Pageable pageable);

    void actualizarDonacionesTrimestrales();

    void realizarMatchmaking();
}
