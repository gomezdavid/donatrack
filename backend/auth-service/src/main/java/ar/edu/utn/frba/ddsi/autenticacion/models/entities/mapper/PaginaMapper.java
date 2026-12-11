package ar.edu.utn.frba.ddsi.autenticacion.models.entities.mapper;

import ar.edu.utn.frba.ddsi.autenticacion.dto.Pagina;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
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

    public static <E, T> Pagina<T> toResponse(Page<E> paginaOriginal, Function<E, T> mapper) {
        return new Pagina<T>(
                paginaOriginal.map(mapper).toList(),
                paginaOriginal.getNumber(),
                paginaOriginal.getSize(),
                paginaOriginal.getTotalPages()
        );
    }

    public static <T> Pagina<T> toResponse(List<T> lista, Pageable pageable) {
        int start = (int) pageable.getOffset();
        int totalPag = (lista.size() + pageable.getPageSize() - 1) / pageable.getPageSize();

        if (start >= lista.size())
            return new Pagina<T>(List.of(), pageable.getPageNumber(), pageable.getPageSize(), totalPag);

        int end = Math.min(start + pageable.getPageSize(), lista.size());
        return new Pagina<T>(lista.subList(start, end), pageable.getPageNumber(), pageable.getPageSize(), totalPag);
    }
}
