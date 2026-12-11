package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.DestacadosResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.InsigniasResponse;
import ar.edu.utn.frba.ddsi.incentivos.dto.PerfilPublicoResponse;

import java.util.List;

public interface InsigniaService {
    List<InsigniasResponse> buscarInsignias(Long id);

    InsigniasResponse cambiarVisibilidad(Long donanteId, Long insigniaId, boolean visible);

    PerfilPublicoResponse perfilPublico(Long donanteId);

    DestacadosResponse destacados();
}
