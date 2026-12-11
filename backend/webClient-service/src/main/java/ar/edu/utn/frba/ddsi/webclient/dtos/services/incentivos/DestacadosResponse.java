package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

import java.util.List;

// periodo en formato yyyy-MM, null si todavia no hay ningun ranking guardado
public record DestacadosResponse(
        String periodo,
        List<DonanteDestacadoResponse> top
) {}
