package ar.edu.utn.frba.ddsi.logistica.dto.seguimiento;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;

// una fila del dashboard de seguimiento: el camion, donde esta y como viene con su ruta
public record SeguimientoCamionResponse(
        CamionResponse camion,
        PosicionResponse posicion,          // null si el camion todavia no reporto
        RutaSeguimientoResponse ruta        // null si no tiene una ruta planificada o en curso
) {}
