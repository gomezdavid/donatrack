package ar.edu.utn.frba.ddsi.donaciones.dto.asignacion;

import java.time.LocalDateTime;

public record ParametrosMatchmakingResponse(
        Double        pesoTextual,
        Double        pesoVolumen,
        Double        pesoTipo,
        Double        factorSuavizado,
        boolean       porDefecto,
        LocalDateTime fechaModificacion,
        String        usuarioModificacion
) {}
