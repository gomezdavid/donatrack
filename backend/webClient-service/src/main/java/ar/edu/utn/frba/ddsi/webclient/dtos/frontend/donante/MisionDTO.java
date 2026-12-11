package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante;

public record MisionDTO(
		Long id,
		String categoria,
		String titulo,
		String descripcion,
		Integer progresoActual,
		Integer progresoTotal,
		Integer progresoRestante,
		String estado
) {
}
