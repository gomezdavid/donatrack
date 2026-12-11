package ar.edu.utn.frba.ddsi.logistica.models.entities.mapper;

import ar.edu.utn.frba.ddsi.logistica.dto.camion.CamionResponse;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.TruckDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.ubicacion.UbicacionResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;

import java.time.LocalDateTime;

public class MapperCamion {
    public static CamionResponse toResponse(Camion camion){
        return new CamionResponse(
            camion.getId(),
            camion.getUsuarioId(),
            camion.getPatente(),
            camion.getAltura(),
            camion.getCapacidadDeVolumen(),
            camion.getCapacidadDeCarga(),
            camion.getEstado()
        );
    }

    public static UbicacionResponse toResponse(UbicacionCamion ubicacionCamion) {
        return new UbicacionResponse(
                toResponse(ubicacionCamion.getCamion()),
                ubicacionCamion.getLatitud(),
                ubicacionCamion.getLongitud(),
                ubicacionCamion.getVelocidad(),
                ubicacionCamion.getTimestamp()
        );
    }

    public static TruckDTO toTruckDTO(Camion camion) {
        return new TruckDTO(
                camion.getPatente(),
                camion.getCapacidadDeCarga(),
                camion.getCapacidadDeVolumen()
        );
    }
}
