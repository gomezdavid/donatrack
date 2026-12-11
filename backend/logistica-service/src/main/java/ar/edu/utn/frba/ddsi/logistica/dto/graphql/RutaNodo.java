package ar.edu.utn.frba.ddsi.logistica.dto.graphql;

import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;

import java.time.LocalDateTime;

// la ruta sin camion ni paradas: las dos cosas son referencias en mongo y se cargan en lote
public record RutaNodo(
        Long id,
        String assignedRouteId,
        EstadoRuta estado,
        LocalDateTime horarioEstimadoInicio,
        LocalDateTime horarioEstimadoFin,
        Double distanciaTotalKm,
        Integer duracionTotalMins,
        LocalDateTime fechaAlta
) {
    public static RutaNodo de(Ruta ruta) {
        return new RutaNodo(
                ruta.getId(),
                ruta.getAssignedRouteId(),
                ruta.getEstado(),
                ruta.getHorarioEstimadoInicio(),
                ruta.getHorarioEstimadoFin(),
                ruta.getDistanciaTotalKm(),
                ruta.getDuracionTotalMins(),
                ruta.getFechaAlta()
        );
    }
}
