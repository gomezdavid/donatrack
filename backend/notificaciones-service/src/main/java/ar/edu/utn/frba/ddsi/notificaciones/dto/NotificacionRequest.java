package ar.edu.utn.frba.ddsi.notificaciones.dto;

// asunto es opcional: si no viene, el mail sale con el asunto generico
public record NotificacionRequest(
        Long destinatarioId,
        String mensaje,
        String asunto
) {
    public NotificacionRequest(Long destinatarioId, String mensaje) {
        this(destinatarioId, mensaje, null);
    }
}
