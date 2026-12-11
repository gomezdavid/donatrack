package ar.edu.utn.frba.ddsi.donaciones.dto.logistica;

public record EntregaResponse(
    Long id,
    Long donanteId,
    Long beneficiarioId,

    String direccion,
    Double latitud,
    Double longitud,

    Double pesoKg,
    Double volumenM3,
    Double cantidad
) {}
