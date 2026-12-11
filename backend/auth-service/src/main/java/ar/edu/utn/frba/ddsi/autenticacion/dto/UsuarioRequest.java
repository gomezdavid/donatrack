package ar.edu.utn.frba.ddsi.autenticacion.dto;

public record UsuarioRequest(
    String username,
    String contrasena
) {}
