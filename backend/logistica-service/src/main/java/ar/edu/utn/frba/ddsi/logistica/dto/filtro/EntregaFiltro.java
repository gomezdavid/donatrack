package ar.edu.utn.frba.ddsi.logistica.dto.filtro;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;

import java.util.List;

public record EntregaFiltro(
		EstadoEntrega estado,
		Long beneficiarioId,
		Long donanteId,
		List<Long> ids
) {}
