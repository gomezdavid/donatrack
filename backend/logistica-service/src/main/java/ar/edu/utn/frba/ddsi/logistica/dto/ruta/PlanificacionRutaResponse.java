package ar.edu.utn.frba.ddsi.logistica.dto.ruta;

import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoPlanificacion;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record PlanificacionRutaResponse (
        Long id,
        String requestId,
        LocalDate fechaPlanificacion,
        List<String>deliveryCodes,
        List<String> deliveriesNoAsignadas,
        EstadoPlanificacion estado,
        LocalDateTime fechaSolicitud,
        LocalDateTime fechaRespuesta
){}
