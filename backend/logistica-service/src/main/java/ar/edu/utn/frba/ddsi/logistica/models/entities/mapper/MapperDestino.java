package ar.edu.utn.frba.ddsi.logistica.models.entities.mapper;

import ar.edu.utn.frba.ddsi.logistica.dto.ruta.DestinoResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Destino;

public class MapperDestino {
    public static DestinoResponse toResponse(Destino destino) {
        return new DestinoResponse(
                destino.getOrden(),
                destino.getHorarioEstimadoLlegada(),
                MapperEntrega.toResponse(destino.getEntrega())
        );
    }
}
