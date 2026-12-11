package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.clients;

public record NewDonanteRequest (
        Long   id,
        String nombre,
        String apellido,
        Long   usuarioId
)
{}
