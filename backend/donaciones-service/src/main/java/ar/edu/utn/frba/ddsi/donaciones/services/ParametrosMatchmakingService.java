package ar.edu.utn.frba.ddsi.donaciones.services;

import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.ParametrosMatchmakingRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.ParametrosMatchmakingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;

public interface ParametrosMatchmakingService {

    // los que usan los algoritmos en cada corrida
    ParametrosMatchmaking vigentes();

    ParametrosMatchmakingResponse obtener();

    ParametrosMatchmakingResponse actualizar(ParametrosMatchmakingRequest request, String usuario);
}
