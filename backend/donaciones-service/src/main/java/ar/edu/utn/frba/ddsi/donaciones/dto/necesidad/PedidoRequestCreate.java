package ar.edu.utn.frba.ddsi.donaciones.dto.necesidad;

public record PedidoRequestCreate(
    Long    subCategoriaId,
    Double  objetivo
) {}
