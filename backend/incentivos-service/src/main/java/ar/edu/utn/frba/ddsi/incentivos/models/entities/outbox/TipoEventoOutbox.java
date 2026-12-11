package ar.edu.utn.frba.ddsi.incentivos.models.entities.outbox;

// viaja como "type" del mensaje: notificaciones decide con esto como leer el payload.
// incentivos solo manda mensajes, los destinatarios los da de alta donaciones
public enum TipoEventoOutbox {
    NOTIFICACION_SOLICITADA
}
