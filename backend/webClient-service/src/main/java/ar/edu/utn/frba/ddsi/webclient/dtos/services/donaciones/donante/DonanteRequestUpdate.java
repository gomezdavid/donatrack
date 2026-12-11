package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donante;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;

public record DonanteRequestUpdate(
        // caso persona humana
        String           nombre,
        String           apellido,
        String           genero,

        // caso persona jurídica
        String razonSocial,
        String tipoOrganizacion,
        String rubro,

        // caso compartido
        DireccionRequest direccion
)
{}