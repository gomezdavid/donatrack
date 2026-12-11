package ar.edu.utn.frba.ddsi.logistica.models.entities.mapper;


import ar.edu.utn.frba.ddsi.logistica.dto.ruta.PlanificacionRutaResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.PlanificacionRuta;

public class MapperPlanificacionRuta {

    public static PlanificacionRutaResponse toResponse(PlanificacionRuta planificacion){
        return new PlanificacionRutaResponse(
                planificacion.getId(),
                planificacion.getRequestId(),
                planificacion.getFechaPlanificacion(),
                planificacion.getDeliveryCodes(),
                planificacion.getDeliveriesNoAsignadas(),
                planificacion.getEstado(),
                planificacion.getFechaSolicitud(),
                planificacion.getFechaRespuesta()
        );

    }
}
