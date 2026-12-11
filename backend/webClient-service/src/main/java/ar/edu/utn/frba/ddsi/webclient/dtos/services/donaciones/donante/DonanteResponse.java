package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioResponse;

import java.time.LocalDate;
import java.util.List;

public record DonanteResponse(
        Long id,

        // caso persona humana
        String    nombre,
        String    apellido,
        LocalDate fechaNacimiento,
        String    genero,

        // caso persona jurídica
        String     razonSocial,
        String     tipoOrganizacion,
        String     rubro,
        List<Long> representantes,

        DireccionDTO direccion,
        String tipoDonante,
        String documento,
        UsuarioResponse usuario
) {}
