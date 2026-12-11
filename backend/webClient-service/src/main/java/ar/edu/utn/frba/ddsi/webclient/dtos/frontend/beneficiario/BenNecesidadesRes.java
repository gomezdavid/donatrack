package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;

import java.time.LocalDate;

public record BenNecesidadesRes(
		PagNomQuery query,
		String descripcion,
		String estado,
		String tipo,
		LocalDate fechaInicio
)
{}
