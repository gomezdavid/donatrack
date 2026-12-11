package ar.edu.utn.frba.ddsi.incentivos.models.entities.mapper;

import ar.edu.utn.frba.ddsi.incentivos.dto.DonanteResponse;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;

public class DonanteMapper {
    public static DonanteResponse toResponse(Donante d) {
        return new DonanteResponse(d.getId(), d.getNombre(), d.getApellido(), d.getNombreCategoria(), d.getDestinatarioId());
    }
}
