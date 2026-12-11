package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante;

import java.time.LocalDate;
import java.util.List;

public record DonacionRealizadaDTO(
		Long id,
		String donacion,
		String entidadDestino,
		LocalDate fecha,
		String cantidad,
		String estado,          // clave para el color del tag (entregado, en-transito, pendiente...)
		String estadoEtiqueta,  // lo que lee el donante
		String categoria,
		List<String> subcategorias,
		String imagenUrl
) {
}
