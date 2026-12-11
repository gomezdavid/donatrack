package ar.edu.utn.frba.ddsi.autenticacion.dto.usuario;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;

import java.util.List;

public record PermisoRequest(
        List<Permiso> permisos
) {}
