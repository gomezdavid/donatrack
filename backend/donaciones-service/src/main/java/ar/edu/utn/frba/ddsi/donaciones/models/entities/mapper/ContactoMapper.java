package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contacto;

public class ContactoMapper {
    public static ContactoDTO toResponse(Contacto contacto){
        return new ContactoDTO(
                contacto.getTipo(),
                contacto.getIdentificador()
        );
    }
}
