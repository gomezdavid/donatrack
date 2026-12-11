package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.util.List;

public record MisionesDonanteResponse(
        String categoriaActual,
        List<MisionProgresoResponse> misiones
) {}
