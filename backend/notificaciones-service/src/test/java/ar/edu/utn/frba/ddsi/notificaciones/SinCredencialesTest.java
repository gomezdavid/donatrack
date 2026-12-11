package ar.edu.utn.frba.ddsi.notificaciones;

import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionRequest;
import ar.edu.utn.frba.ddsi.notificaciones.dto.NotificacionResponse;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Contacto;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.Destinatario;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Contacto.MedioNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificacion.EstadoNotificacion;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.NotificadorMail;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.NotificadorSMS;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.NotificadorWhatsapp;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos.EnviadorMailJava;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos.EnviadorTwilioSMS;
import ar.edu.utn.frba.ddsi.notificaciones.models.entities.Notificador.externos.EnviadorTwilioWhatsapp;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.DestinatarioRepository;
import ar.edu.utn.frba.ddsi.notificaciones.models.repositories.NotificacionesRepository;
import ar.edu.utn.frba.ddsi.notificaciones.services.impl.NotificacionesServiceImpl;
import org.junit.jupiter.api.Test;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// las credenciales de gmail y twilio ya no estan en el repo: sin ellas el servicio tiene que
// arrancar igual y un envio que falla queda cancelado sin tirar abajo nada
class SinCredencialesTest {

	@Test
	void losEnviadoresSeCreanConLasCredencialesVacias() {
		assertDoesNotThrow(() -> new EnviadorTwilioSMS("", "", ""));
		assertDoesNotThrow(() -> new EnviadorTwilioWhatsapp("", "", ""));
		assertDoesNotThrow(() -> new EnviadorMailJava(new JavaMailSenderImpl(), ""));
	}

	@Test
	void sinRemitenteElMailFallaAntesDeSalir() {
		EnviadorMailJava mail = new EnviadorMailJava(new JavaMailSenderImpl(), "");

		assertThrows(RuntimeException.class, () -> mail.enviar("ana@mail.com", "asunto", "hola"));
	}

	@Test
	void siElEnvioFallaLaNotificacionQuedaCanceladaYNoSeCaeNada() {
		DestinatarioRepository destinatarios = mock(DestinatarioRepository.class);
		Destinatario destinatario = mock(Destinatario.class);
		Contacto contacto = mock(Contacto.class);
		when(contacto.getIdentificador()).thenReturn("ana@mail.com");
		when(destinatario.getMedioNotificacionPredeterminado()).thenReturn(MedioNotificacion.EMAIL);
		when(destinatario.getContactoPredeterminado()).thenReturn(contacto);
		when(destinatarios.findById(7L)).thenReturn(Optional.of(destinatario));

		NotificadorMail mailSinRemitente = new NotificadorMail(new EnviadorMailJava(new JavaMailSenderImpl(), ""));
		NotificacionesServiceImpl servicio = new NotificacionesServiceImpl(
				mock(NotificacionesRepository.class), destinatarios, mailSinRemitente,
				mock(NotificadorSMS.class), mock(NotificadorWhatsapp.class), "");

		NotificacionResponse respuesta = assertDoesNotThrow(() -> servicio.enviar(new NotificacionRequest(7L, "hola")));

		assertEquals(EstadoNotificacion.CANCELADA, respuesta.estado());
	}
}
