package ar.edu.utn.frba.ddsi.notificaciones.dto;

import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;

public record ContactoResponse (
        MedioNotificacion medioNotificacion,
        String identificador
) {}
