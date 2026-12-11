package ar.edu.utn.frba.ddsi.webclient.exceptions;

public class ServerDownException extends RuntimeException {
	public ServerDownException(String message) {
		super(message);
	}
}
