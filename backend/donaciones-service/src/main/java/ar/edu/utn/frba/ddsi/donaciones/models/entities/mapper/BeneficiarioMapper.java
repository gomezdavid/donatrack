package ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper;

import ar.edu.utn.frba.ddsi.donaciones.dto.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;

public class BeneficiarioMapper {

    public static BeneficiarioResponse toResponse(Beneficiario beneficiario){
        return new BeneficiarioResponse(
                beneficiario.getId(),
                beneficiario.getTipoEntidad(),
                beneficiario.getRazonSocial(),
                DireccionMapper.toDTO(beneficiario.getDireccion()),
                UsuarioMapper.toResponse(beneficiario.getUsuario())
        );
    }
}
