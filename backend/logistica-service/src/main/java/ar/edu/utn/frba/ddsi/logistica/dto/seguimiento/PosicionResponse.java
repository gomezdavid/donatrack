package ar.edu.utn.frba.ddsi.logistica.dto.seguimiento;

import java.time.LocalDateTime;

public record PosicionResponse(
        Double latitud,
        Double longitud,
        Double velocidad,
        LocalDateTime timestamp
) {}
