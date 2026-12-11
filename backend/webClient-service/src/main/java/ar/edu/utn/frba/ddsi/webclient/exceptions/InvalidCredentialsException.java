package ar.edu.utn.frba.ddsi.webclient.exceptions;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Usuario o contraseña inválidos");
    }
}
