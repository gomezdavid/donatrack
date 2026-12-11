package ar.edu.utn.frba.ddsi.autenticacion.dto.google;

// lo que le devuelve google al cliente web despues de que la persona elige su cuenta.
// redirectUri tiene que ser la misma con la que se pidio el codigo, sino google lo rechaza
public record GoogleLoginRequest(
    String code,
    String redirectUri
) {}
