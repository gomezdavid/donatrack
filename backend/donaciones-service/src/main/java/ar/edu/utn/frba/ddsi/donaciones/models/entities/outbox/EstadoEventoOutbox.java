package ar.edu.utn.frba.ddsi.donaciones.models.entities.outbox;

public enum EstadoEventoOutbox {
    // todavia no salio (o fallo y espera su proximo intento)
    PENDIENTE,
    // rabbit confirmo que lo recibio
    ENVIADO,
    // se agotaron los intentos: queda en la tabla para revisarlo a mano
    FALLIDO
}
