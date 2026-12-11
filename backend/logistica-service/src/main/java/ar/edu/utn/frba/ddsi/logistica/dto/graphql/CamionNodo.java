package ar.edu.utn.frba.ddsi.logistica.dto.graphql;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;

public record CamionNodo(
        Long id,
        Long usuarioId,
        String patente,
        EstadoCamion estado,
        Double capacidadDeCarga,
        Double capacidadDeVolumen,
        Double altura
) {
    public static CamionNodo de(Camion camion) {
        return new CamionNodo(
                camion.getId(),
                camion.getUsuarioId(),
                camion.getPatente(),
                camion.getEstado(),
                camion.getCapacidadDeCarga(),
                camion.getCapacidadDeVolumen(),
                camion.getAltura()
        );
    }
}
