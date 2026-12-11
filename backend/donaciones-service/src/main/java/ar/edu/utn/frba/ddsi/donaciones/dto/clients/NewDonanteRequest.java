package ar.edu.utn.frba.ddsi.donaciones.dto.clients;

public record NewDonanteRequest (
        Long   id,
        String nombre,
        String apellido,
        Long   usuarioId
)
{}
