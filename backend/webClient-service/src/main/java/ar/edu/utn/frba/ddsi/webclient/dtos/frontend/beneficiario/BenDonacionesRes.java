package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;

public record BenDonacionesRes(
		Long necesidadId,
		String donante,
		String estado,
		PagNomQuery query
) {
}
