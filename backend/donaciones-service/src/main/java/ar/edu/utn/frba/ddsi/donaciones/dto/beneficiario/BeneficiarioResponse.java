package ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.UsuarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;

public record BeneficiarioResponse(
        Long            id,
        TipoEntidad     tipoEntidad,
        String          razon,
        DireccionDTO    direccion,
        UsuarioResponse usuario
)
{}
