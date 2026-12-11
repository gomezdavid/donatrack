package ar.edu.utn.frba.ddsi.logistica.dto.ruta;
import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record RutaResponse (
        Long id,
        String assignedRouteId,
        CamionResponse camion,
        LocalDate fecha,
        EstadoRuta estado,
        LocalDateTime horarioEstimadoInicio,
        LocalDateTime horarioEstimadoFin,
        Double distanciaTotalKm,
        Integer duracionTotalMins,
        List<DestinoResponse> destinos
){}
