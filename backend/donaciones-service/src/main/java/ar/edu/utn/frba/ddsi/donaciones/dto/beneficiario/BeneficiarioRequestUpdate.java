package ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario;

import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.ContactoDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.donaciones.dto.usuario.DireccionRequest;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;

import java.util.List;

public record BeneficiarioRequestUpdate (
        TipoEntidad      tipoEntidad,
        String           razon,
        DireccionRequest direccion
){}
