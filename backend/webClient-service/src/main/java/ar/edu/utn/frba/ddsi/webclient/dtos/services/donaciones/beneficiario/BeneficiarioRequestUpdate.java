package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionRequest;

public record BeneficiarioRequestUpdate (
        String tipoEntidad,
        String razon,
        DireccionRequest direccion
){}
