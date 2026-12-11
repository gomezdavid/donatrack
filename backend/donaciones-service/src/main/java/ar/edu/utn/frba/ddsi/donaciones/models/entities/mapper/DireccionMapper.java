package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;

public class DireccionMapper {
    public static DireccionDTO toDTO(Direccion dir){
        return new DireccionDTO(dir.getDireccion(), dir.getLatitud(), dir.getLongitud());
    }

    public static Direccion toEntity(DireccionDTO dir){
        return new Direccion(dir.direccion(), dir.latitud(), dir.longitud());
    }
}
