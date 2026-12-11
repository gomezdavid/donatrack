package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;

import java.util.function.Function;

public class PaginaMapper {

	public static <E, T> Pagina<T> toResponse(Pagina<E> paginaOriginal, Function<E, T> mapper) {
		return new Pagina<T>(
				paginaOriginal.elementos().stream().map(mapper).toList(),
				paginaOriginal.numeroPag(),
				paginaOriginal.tamanoPag(),
				paginaOriginal.totalPag()
		);
	}
}
