package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

import java.util.List;

public record InicioRutaEvent(
        Long rutaId,
        List<Long> entidadBeneficiariaIds,
        List<Long> donanteIds,
        String urlMapaInteractivo
) {}