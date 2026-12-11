package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import java.util.List;

// totalPag y totalElementos solo se calculan si el cliente los pide (es un count aparte),
// si no quedan en null y graphql nunca los lee
public record PaginaGraphQL<T>(
        List<T> elementos,
        int numeroPag,
        int tamanoPag,
        Integer totalPag,
        Long totalElementos
) {}
