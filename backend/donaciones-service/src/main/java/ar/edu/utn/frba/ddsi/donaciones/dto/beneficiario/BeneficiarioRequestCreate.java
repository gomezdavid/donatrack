package ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;

public record BeneficiarioRequestCreate(
        TipoEntidad      tipoEntidad,
        String           razon,
        String           telefono,
        String           mail,      // mail del representante: la consigna pide telefono y mails de representantes
        DireccionRequest direccion,
        UsuarioRequest   usuario,
        CoorDTO          coordenada
)
{}