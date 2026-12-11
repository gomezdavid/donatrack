package ar.edu.utn.frba.ddsi.incentivos.dto;

public record DonanteResponse(
        Long id,
        String nombre,
        String apellido,
        String categoria,
        Long usuarioId
) {}
