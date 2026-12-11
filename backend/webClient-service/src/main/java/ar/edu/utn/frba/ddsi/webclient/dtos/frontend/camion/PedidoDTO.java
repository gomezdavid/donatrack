package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion;

import java.time.LocalDate;

public record PedidoDTO(
		Long   id,
		String nombre,
		Double cantidad,
		String unidad,
		Long beneficiarioId,
		LocalDate fecha
) {}
