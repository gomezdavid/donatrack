package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;

import java.time.LocalDate;

public record BenNecesidadesReq(
		PickerDTO pedido,
		String descripcion,
		String estado,
		String tipo,
		LocalDate fechaInicio,

		Long aplicar,
		Long clear
) {}
