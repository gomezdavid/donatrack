package ar.edu.utn.frba.ddsi.logistica.dto.usuario;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;

public record UsuarioResponse(Long id, String username, Rol rol) {}
