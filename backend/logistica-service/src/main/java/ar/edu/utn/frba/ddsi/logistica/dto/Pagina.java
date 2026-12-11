package ar.edu.utn.frba.ddsi.logistica.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

public record Pagina<T> (
    List<T> elementos,
    int numeroPag,
    int tamanoPag,
    int totalPag
) {
    public static <E, T> Pagina<T> toDTO(Page<E> paginaOriginal, Function<E, T> mapper) {
        return new Pagina<T>(
            paginaOriginal.map(mapper).toList(),
            paginaOriginal.getNumber(),     // Arranca en 0
            paginaOriginal.getSize(),
            paginaOriginal.getTotalPages()
        );
    }
}
