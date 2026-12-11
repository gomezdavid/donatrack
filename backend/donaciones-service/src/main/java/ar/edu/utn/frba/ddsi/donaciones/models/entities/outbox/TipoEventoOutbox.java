package ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox;

// viaja como "type" del mensaje: notificaciones decide con esto como leer el payload
public enum TipoEventoOutbox {
    DESTINATARIO_REGISTRADO,
    NOTIFICACION_SOLICITADA
}
