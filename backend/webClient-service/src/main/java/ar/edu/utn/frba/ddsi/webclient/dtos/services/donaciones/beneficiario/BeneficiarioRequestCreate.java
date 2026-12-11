package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.CoorDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.UsuarioRequest;

public record BeneficiarioRequestCreate(
        String tipoEntidad,
        String razon,
        String telefono,
        String mail,
        DireccionRequest direccion,
        UsuarioRequest usuario,
        CoorDTO coordenada
)
{}