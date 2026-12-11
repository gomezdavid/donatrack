package ar.edu.utn.frba.ddsi.logistica.services;

import ar.edu.utn.frba.ddsi.logistica.dto.ruta.PlanificacionRutaResponse;

public interface PlanificacionService {
    PlanificacionRutaResponse findById(Long id);

    void solicitarPlanificacion();
}
