package ar.edu.utn.frba.ddsi.autenticacion.dto.google;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

// los datos de la persona que devuelve google (endpoint userinfo de openid connect)
@JsonIgnoreProperties(ignoreUnknown = true)
public record CuentaGoogle(
    String email,
    @JsonProperty("email_verified") Boolean mailVerificado,
    @JsonProperty("given_name")     String nombre,
    @JsonProperty("family_name")    String apellido
) {}
