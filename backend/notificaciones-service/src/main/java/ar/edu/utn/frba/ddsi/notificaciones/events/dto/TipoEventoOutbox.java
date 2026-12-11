package ar.edu.utn.frba.ddsi.notificaciones.events.dto;

// llega en el "type" del mensaje que publican los outbox de donaciones e incentivos
public enum TipoEventoOutbox {
    // payload con el formato de DestinatarioRequest
    DESTINATARIO_REGISTRADO,
    // payload con el formato de NotificacionRequest
    NOTIFICACION_SOLICITADA
}
