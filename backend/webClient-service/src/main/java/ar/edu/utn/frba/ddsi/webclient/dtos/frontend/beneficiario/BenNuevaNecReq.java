package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PickerDTO;

public record BenNuevaNecReq(
		// datos
		String descripcion,
		String tipo,
		Long cantidadDias,
		Double cantidad,

		// buscadores
		PickerDTO pedido,
		PickerDTO categoria,

		// botones
		String buscar,
		String registrar,
		Long   agregar,
		Long   borrar
) {}
