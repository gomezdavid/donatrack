package ar.edu.utn.frba.ddsi.webclient.dtos.services.incentivos;

public record DonanteCreateRequest(
        Long id,        // id que viene de donaciones-service, opcional
        String nombre,
        String apellido,
        Long usuarioId
) {
}
