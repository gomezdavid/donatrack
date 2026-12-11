package ar.edu.utn.frba.ddsi.logistica.models.entities.mapper;
import ar.edu.utn.frba.ddsi.logistica.dto.ruta.RutaResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.RouteResultDTO;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class MapperRuta {
    public static RutaResponse toResponse(Ruta ruta){
        return new RutaResponse(
                ruta.getId(),
                ruta.getAssignedRouteId(),
                ruta.getCamion() != null ? MapperCamion.toResponse(ruta.getCamion()) : null,
                ruta.getHorarioEstimadoInicio().toLocalDate(),
                ruta.getEstado(),
                ruta.getHorarioEstimadoInicio(),
                ruta.getHorarioEstimadoFin(),
                ruta.getDistanciaTotalKm(),
                ruta.getDuracionTotalMins(),
                ruta.getDestinos().stream().map(MapperDestino::toResponse).toList()
        );
    }

    // ojo, id queda en null
    public static Ruta toEntity(RouteResultDTO route, Camion camion, List<Destino> destinos){
        return Ruta
                .builder()
                .assignedRouteId(route.assignedRouteId())
                .horarioEstimadoInicio(LocalDateTime.parse(route.estimatedStartTime(), DateTimeFormatter.ISO_DATE_TIME))
                .horarioEstimadoFin(LocalDateTime.parse(route.estimatedEndTime(), DateTimeFormatter.ISO_DATE_TIME))
                .distanciaTotalKm(route.totalDistanceKm())
                .duracionTotalMins(route.totalDurationMins())
                .camion(camion)
                .estado(EstadoRuta.PLANIFICA)
                .destinos(destinos)
                .build();
    }
}
