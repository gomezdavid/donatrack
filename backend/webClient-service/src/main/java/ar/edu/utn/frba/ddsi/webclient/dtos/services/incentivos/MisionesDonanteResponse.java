package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

import java.util.List;

public record MisionesDonanteResponse(
        String categoriaActual,
        List<MisionProgresoResponse> misiones
) {}
