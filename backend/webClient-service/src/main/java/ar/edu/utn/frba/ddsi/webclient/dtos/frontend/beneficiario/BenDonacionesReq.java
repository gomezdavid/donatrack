package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;

public record BenDonacionesReq(
	// elementos
	PickerDTO pedido,
	String    donante,
	Long      necesidadId,
	String    estado,

	// botones
	String buscar,
	String limpiar
) {}
