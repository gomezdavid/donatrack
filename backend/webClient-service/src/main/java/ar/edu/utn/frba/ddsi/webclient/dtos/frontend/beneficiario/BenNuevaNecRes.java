package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons.PagNomQuery;

import java.util.List;

public record BenNuevaNecRes(
		// datos
		String descripcion,
		String tipo,
		Long   cantidadDias,
		Double cantidad,

		PagNomQuery catQuery,
		PagNomQuery pedQuery,

		List<PedidoDTO> pedidos
) {}
