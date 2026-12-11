package ar.edu.utn.frba.ddsi.webclient.dtos.services.notificaciones;

public record ContactoRequest(
        MedioNotificacion medioNotificacion,
        String identificador
) {
}
