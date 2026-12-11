package ar.edu.utn.frba.ddsi.webclient.utils;

import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// los callers arman el mensaje de la excepcion con la url interna del servicio, el status y el
// body de la API: eso va al log, no a la pantalla. A la persona le mostramos el "message" que
// mando la API (las validaciones, ej "El usuario ya existe") o, si no hay, un texto generico
public final class MensajeError {
	private static final Pattern MENSAJE_API = Pattern.compile("\"message\"\\s*:\\s*\"([^\"]*)\"");
	// pistas de que es un error tecnico (urls, stacktraces, sql, json) y no un mensaje para la persona
	private static final Pattern TECNICO = Pattern.compile(
			"https?://|Body:|Exception|\\bjava\\.|\\bat [\\w$.]+\\(|[{}<>\\n]|\\bSQL|JDBC|could not|constraint",
			Pattern.CASE_INSENSITIVE);
	// los errores 5xx de WebClient arrancan asi ("500 Internal Server Error from POST http://...")
	private static final Pattern ERROR_DEL_SERVIDOR = Pattern.compile("\\b5\\d\\d [A-Z][A-Za-z ]* from ");
	private static final int LARGO_MAXIMO = 200;

	private MensajeError() {}

	public static String paraUsuario(Exception e, String porDefecto) {
		// si un servicio esta caido o fallo por dentro (5xx) no hay nada util para mostrar
		if (e == null || e instanceof ServerDownException || e.getMessage() == null)
			return porDefecto;

		String mensaje = e.getMessage();
		if (ERROR_DEL_SERVIDOR.matcher(mensaje).find())
			return porDefecto;
		Matcher api = MENSAJE_API.matcher(mensaje);
		String candidato = api.find()
				? api.group(1)
				: (e instanceof BadRequestException || e instanceof BusinessException) ? mensaje : null;

		if (candidato == null || candidato.isBlank() || candidato.length() > LARGO_MAXIMO
				|| TECNICO.matcher(candidato).find())
			return porDefecto;
		return candidato;
	}
}
