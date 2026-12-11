package ar.edu.utn.frba.ddsi.logistica.events.dto;

import java.util.List;

public record InicioRutaEvent(
        Long rutaId,
        List<Long> entidadBeneficiariaIds,
        List<Long> donanteIds,
        String urlMapaInteractivo
) {}