package ar.edu.utn.frba.ddsi.donaciones.dto.clients;

// mismo formato que el NotificacionRequest de notificaciones. el asunto es opcional:
// si viene null el mail sale con el asunto generico
public record MensajeRequest(
    Long destinatarioId,
    String mensaje,
    String asunto
)
{}
