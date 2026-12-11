package ar.edu.utn.frba.ddsi.autenticacion.dto.usuario;

public record ContrasenaRequest(
        String actual,
        String nueva
) {}
