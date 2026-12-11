package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;

public record DonanteRequestUpdate(
        // caso persona humana
        String           nombre,
        String           apellido,
        String           genero,

        // caso persona jurídica
        String           razonSocial,
        TipoOrganizacion tipoOrganizacion,
        Rubro            rubro,

        // caso compartido
        DireccionRequest direccion
)
{}