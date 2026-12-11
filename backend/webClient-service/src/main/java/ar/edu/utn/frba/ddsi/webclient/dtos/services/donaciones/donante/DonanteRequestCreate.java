package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;

import java.time.LocalDate;


public record DonanteRequestCreate(
        // persona humana
        String           nombre,
        String           apellido,
        LocalDate        fechaNacimiento,
        String           genero,

        // persona jurídica
        String razonSocial,
        String tipoOrganizacion,
        String rubro,

        // compartido
        String tipoDonante,
        String mail,
        String documento,
        DireccionRequest direccion,
        UsuarioRequest usuario,

        Boolean           bienvenida
)
{}
