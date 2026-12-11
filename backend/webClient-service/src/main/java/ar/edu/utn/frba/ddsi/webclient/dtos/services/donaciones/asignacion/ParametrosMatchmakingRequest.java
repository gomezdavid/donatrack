package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.asignacion;

import java.io.Serializable;

// serializable porque viaja como flash attribute (en la sesion) cuando el guardado falla
public record ParametrosMatchmakingRequest(
        Double pesoTextual,
        Double pesoVolumen,
        Double pesoTipo,
        Double factorSuavizado
) implements Serializable {}
