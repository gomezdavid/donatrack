package ar.edu.utn.frba.ddsi.incentivos.dto;

public record DonanteCreateRequest(
        Long id,        // el mismo id del donante en donaciones-service, obligatorio (no se genera)
        String nombre,
        String apellido,
        Long usuarioId
) {}
