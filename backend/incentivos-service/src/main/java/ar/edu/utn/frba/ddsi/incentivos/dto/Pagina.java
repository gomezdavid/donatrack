package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.util.List;
import java.util.function.Function;

public record Pagina<T> (
    List<T> elementos,
    int numeroPag,
    int tamanoPag,
    int totalPag
) {
    public static <E, T> Pagina<T> toDTO(Pagina<E> paginaOriginal, Function<E, T> mapper) {
        return new Pagina<T>(
                paginaOriginal.elementos().stream().map(mapper).toList(),
                paginaOriginal.numeroPag(),
                paginaOriginal.tamanoPag(),
                paginaOriginal.totalPag()
        );
    }
}
