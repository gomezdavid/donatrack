package ar.edu.utn.frba.ddsi.logistica.services;


import ar.edu.utn.frba.ddsi.logistica.dto.Pagina;
import ar.edu.utn.frba.ddsi.logistica.dto.filtro.UbicacionFiltro;
import ar.edu.utn.frba.ddsi.logistica.dto.ubicacion.UbicacionResponse;
import ar.edu.utn.frba.ddsi.logistica.events.dto.UbicacionRequestDTO;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import org.springframework.data.domain.Pageable;


public interface UbicacionService {
    void registrarUbicacion(UbicacionRequestDTO request);
    UbicacionCamion obtenerUltimaUbicacion(String camionId);

    Pagina<UbicacionResponse> obtenerUltimasUbicaciones(UbicacionFiltro filtro, Pageable pageable);
}