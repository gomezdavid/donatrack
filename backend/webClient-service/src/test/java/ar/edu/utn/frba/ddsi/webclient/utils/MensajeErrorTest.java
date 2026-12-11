package ar.edu.utn.frba.ddsi.webclient.utils;

import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// a la persona le llega el motivo que mando la API o un texto generico, nunca urls ni stacktraces
class MensajeErrorTest {
	private static final String GENERICO = "No pudimos completar la operación.";

	@Test
	void elMensajeDeNegocioSeMuestra() {
		assertEquals("El usuario ya existe",
				MensajeError.paraUsuario(new BadRequestException("El usuario ya existe"), GENERICO));
	}

	@Test
	void delBodyDeLaApiSeSacaSoloElMessage() {
		Exception e = new ResourceNotFoundException("Recurso no encontrado: 404 Not Found from GET http://donaciones-service:8080/donantes/9\n"
				+ "Body: {\"error\":\"not found\",\"message\":\"el donante no existe\"}");

		assertEquals("el donante no existe", MensajeError.paraUsuario(e, GENERICO));
	}

	@Test
	void losErroresTecnicosNoSeMuestran() {
		assertEquals(GENERICO, MensajeError.paraUsuario(
				new BadRequestException("400 Bad Request from POST http://auth-service:8085/usuarios"), GENERICO));
		assertEquals(GENERICO, MensajeError.paraUsuario(
				new RuntimeException("oucrrió un error inesperado: java.lang.NullPointerException"), GENERICO));
		assertEquals(GENERICO, MensajeError.paraUsuario(
				new ServerDownException("Error en el servicio: 503 from GET http://media-service:8086"), GENERICO));
	}

	@Test
	void losMensajesDeUnErrorInternoNoSeMuestranAunqueVenganEnElBody() {
		Exception e = new RuntimeException("Error en llamada al API: 500 Internal Server Error from POST http://donaciones-service:8080/donantes\n"
				+ "Body: {\"error\":\"internal_error\",\"message\":\"Duplicate entry 'ana' for key 'username'\"}");

		assertEquals(GENERICO, MensajeError.paraUsuario(e, GENERICO));
	}
}
