package ar.edu.utn.frba.ddsi.autenticacion.dto.filtro;

import java.util.List;

public record UsuarioFiltro (
		List<Long> ids,
		String username
)
{}
