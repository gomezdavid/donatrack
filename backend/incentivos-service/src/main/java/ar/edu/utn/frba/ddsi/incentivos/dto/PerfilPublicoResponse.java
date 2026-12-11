package ar.edu.utn.frba.ddsi.incentivos.dto;

import java.util.List;

// lo que cualquiera puede ver de un donante: nombre, categoria y las insignias que marco visibles
public record PerfilPublicoResponse(
        Long donanteId,
        String nombre,
        String categoria,
        List<InsigniaPublicaResponse> insignias
) {}
