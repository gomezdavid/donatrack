package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.home;


import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;

import java.util.List;

public record EntregaDTO(
		BeneficiarioResponse beneficiario,
		List<SubDonacionResponse> subDonaciones
) {}
