package ar.edu.utn.frba.ddsi.donaciones.dto.filtro;

import java.util.List;

public record BeneficiarioFiltro(
		String nombre,
		List<Long> ids
) {
}
