package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;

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
        String            razonSocial,
        TipoOrganizacion  tipoOrganizacion,
        Rubro             rubro,
        List<Long>        representantes,

        DireccionDTO      direccion,
        TipoDonante       tipoDonante,
        String            documento,
        UsuarioResponse   usuario
) {}
