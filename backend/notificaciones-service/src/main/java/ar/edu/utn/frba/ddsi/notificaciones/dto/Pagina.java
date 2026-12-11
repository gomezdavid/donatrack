package ar.edu.utn.frba.ddsi.notificaciones.dto;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

public record Pagina<T> (
    List<T> elementos,
    long numeroPag,
    long tamanoPag,
    long totalPag
) {
    public static <E, T> Pagina<T> toDTO(Pagina<E> paginaOriginal, Function<E, T> mapper) {
        return new Pagina<T>(
                paginaOriginal.elementos().stream().map(mapper).toList(),
                paginaOriginal.numeroPag(),
                paginaOriginal.tamanoPag(),
                paginaOriginal.totalPag()
        );
    }

    public Pagina(Page<T> pag){
        this(
                pag.stream().toList(),
                pag.getNumber(),
                pag.getSize(),
                pag.getTotalPages()
        );
    }
}
