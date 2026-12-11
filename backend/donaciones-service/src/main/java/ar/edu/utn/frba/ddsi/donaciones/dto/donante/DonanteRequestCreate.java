package ar.edu.utn.frba.ddsi.donaciones.dto.donante;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;

import java.time.LocalDate;


public record DonanteRequestCreate(
        // persona humana
        String           nombre,
        String           apellido,
        LocalDate        fechaNacimiento,
        String           genero,

        // persona jurídica
        String           razonSocial,
        TipoOrganizacion tipoOrganizacion,
        Rubro            rubro,

        // compartido
        TipoDonante      tipoDonante,
        String           mail,
        DireccionRequest direccion,
        String           documento,
        UsuarioRequest   usuario,

        Boolean bienvenida
)
{}
