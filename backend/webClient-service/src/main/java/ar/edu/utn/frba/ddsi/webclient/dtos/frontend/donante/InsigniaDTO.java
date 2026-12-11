package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante;

public record InsigniaDTO(
		Long id,
		String nombre,
		String estado,
		String descripcion,
		String categoria,
		boolean visible
) {
}
