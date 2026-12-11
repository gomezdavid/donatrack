package ar.edu.utn.frba.ddsi.incentivos.services;

import ar.edu.utn.frba.ddsi.incentivos.dto.MetricasDonanteResponse;

public interface MetricasService {
    MetricasDonanteResponse buscarMetricas(Long id);
}
