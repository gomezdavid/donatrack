package ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones;

public record ContactoResponse(
        MedioNotificacion medioNotificacion,
        String identificador
) {
}
