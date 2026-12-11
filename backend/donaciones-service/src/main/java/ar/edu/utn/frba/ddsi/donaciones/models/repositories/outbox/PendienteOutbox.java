package ar.edu.utn.frba.ddsi.donaciones.models.repositories.outbox;

// lo minimo para saber si un evento tiene otros del mismo agregado esperando antes que el
public record PendienteOutbox(String agregado, Long id) {}
