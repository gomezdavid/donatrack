package ar.edu.utn.frba.ddsi.logistica.dto.seguimiento;

import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;

import java.time.LocalDateTime;
import java.util.List;

public record RutaSeguimientoResponse(
        Long id,
        EstadoRuta estado,
        LocalDateTime horarioEstimadoInicio,
        LocalDateTime horarioEstimadoFin,
        Double distanciaTotalKm,
        long paradasVisitadas,
        int paradasTotales,
        Integer proximaParada,              // orden de la parada a la que va el camion
        List<ParadaResponse> paradas
) {}
