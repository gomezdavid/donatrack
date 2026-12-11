package ar.edu.utn.frba.ddsi.webclient.exceptions;


import org.springframework.security.core.AuthenticationException;

public class AuthenticationServiceUnavailableException
    extends AuthenticationException {
  public AuthenticationServiceUnavailableException(String message, Throwable cause) {
    super(message, cause);
  }
}