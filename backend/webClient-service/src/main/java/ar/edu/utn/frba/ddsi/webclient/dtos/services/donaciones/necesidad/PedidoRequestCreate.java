package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad;

public record PedidoRequestCreate(
    Long    subCategoriaId,
    Double  objetivo
) {}
