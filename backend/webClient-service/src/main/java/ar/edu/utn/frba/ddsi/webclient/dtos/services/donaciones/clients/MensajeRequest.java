package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.clients;

public record MensajeRequest(
    Long destinatarioId,
    String mensaje
)
{}
