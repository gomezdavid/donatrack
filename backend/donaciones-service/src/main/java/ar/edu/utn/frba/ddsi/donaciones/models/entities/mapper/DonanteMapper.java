package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;
import ar.edu.utn.frba.ddsi.donaciones.dto.donante.DonanteResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.clients.NewDonanteRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.models.Asignado;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Contacto;

import java.util.List;

public class DonanteMapper {

    public static DonanteResponse toResponse(Donante donante) {
        return new DonanteResponse(
                donante.getId(),
                donante.getNombre(),
                donante.getApellido(),
                donante.getFechaNacimiento(),
                donante.getGenero(),
                donante.getRazonSocial(),
                donante.getTipoOrganizacion(),
                donante.getRubro(),
                null,
                DireccionMapper.toDTO(donante.getDireccion()),
                donante.getTipoDonante(),
                donante.getDocumento(),
                UsuarioMapper.toResponse(donante.getUsuario())
        );
    }

    public static DonanteResponse toResponse(Donante donante, List<Donante> representantes) {
        return new DonanteResponse(
                donante.getId(),
                donante.getNombre(),
                donante.getApellido(),
                donante.getFechaNacimiento(),
                donante.getGenero(),
                donante.getRazonSocial(),
                donante.getTipoOrganizacion(),
                donante.getRubro(),
                representantes.stream().map(Donante::getId).toList(),
                DireccionMapper.toDTO(donante.getDireccion()),
                donante.getTipoDonante(),
                donante.getDocumento(),
                UsuarioMapper.toResponse(donante.getUsuario())
        );
    }

    public static NewDonanteRequest toNewDonanteRequest(Donante donante){
        boolean flag = donante.getTipoDonante() == TipoDonante.HUMANO;

        return new NewDonanteRequest(
                donante.getId(),
                flag ? donante.getNombre() : donante.getRazonSocial(),
                flag ? donante.getApellido() : "",
                donante.getUsuario().getId()
        );
    }
}
