package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

import java.util.List;

public record PaginaRanking<T>(
        List<T> content,
        int number,
        int size,
        int totalPages
) {}
