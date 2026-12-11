package ar.edu.utn.frba.ddsi.webclient.services.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.EstadoSubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BeneficiarioServiceTest {

	@Mock
	private ClientApiCaller caller;

	private BeneficiarioService service;

	@BeforeEach
	void setUp() {
		service = new BeneficiarioService(caller);
		ReflectionTestUtils.setField(service, "donacionesUrl", "http://donaciones");
		ReflectionTestUtils.setField(service, "logisticaUrl", "http://logistica");
	}

	private static MockMultipartFile foto(String nombre) {
		return new MockMultipartFile("fotoEntrega", nombre, "image/jpeg", new byte[]{1, 2, 3});
	}

	@Test
	void sinFotosNoSeConfirma() {
		assertThrows(BadRequestException.class, () -> service.confirmarEntrega(5L, "ok", List.of()));
		assertThrows(BadRequestException.class, () -> service.confirmarEntrega(5L, "ok", null));
		verifyNoInteractions(caller);
	}

	@Test
	void masDeCincoFotosNoSeConfirma() {
		List<MultipartFile> fotos = new ArrayList<>();
		for (int i = 0; i <= BeneficiarioService.MAX_FOTOS; i++)
			fotos.add(foto("f" + i + ".jpg"));

		assertThrows(BadRequestException.class, () -> service.confirmarEntrega(5L, "ok", fotos));
		verifyNoInteractions(caller);
	}

	@Test
	void unaFotoQueNoEsImagenFrenaLaConfirmacion() {
		MockMultipartFile pdf = new MockMultipartFile("fotoEntrega", "remito.pdf", "application/pdf", new byte[]{1});

		BadRequestException e = assertThrows(BadRequestException.class,
				() -> BeneficiarioService.validarFotos(List.of(foto("a.jpg"), pdf)));
		assertEquals("La foto remito.pdf no es JPG, PNG o WEBP.", e.getMessage());
	}

	@Test
	void unaFotoDeMasDeDiezMegasFrenaLaConfirmacion() {
		MockMultipartFile pesada = new MockMultipartFile("fotoEntrega", "grande.png", "image/png",
				new byte[10 * 1024 * 1024 + 1]);

		assertThrows(BadRequestException.class, () -> BeneficiarioService.validarFotos(List.of(pesada)));
	}

	@Test
	void losArchivosVaciosDelFormularioNoCuentan() {
		MockMultipartFile vacio = new MockMultipartFile("fotoEntrega", "", "application/octet-stream", new byte[0]);

		assertEquals(1, BeneficiarioService.validarFotos(List.of(foto("a.jpg"), vacio)).size());
	}

	@Test
	void confirmarAvisaALogisticaYSubeCadaFotoAlCambioDeEstado() {
		when(caller.post(any(URI.class), any(), eq(EstadoSubDonacionResponse.class)))
				.thenReturn(new EstadoSubDonacionResponse(99L, 1L, "Entregado", "ok", null));

		int fallidas = service.confirmarEntrega(5L, "  llegó todo  ", List.of(foto("a.jpg"), foto("b.jpg"), foto("c.jpg")));

		ArgumentCaptor<ConfirmarEntregaRequest> body = ArgumentCaptor.forClass(ConfirmarEntregaRequest.class);
		verify(caller).post(eq(URI.create("http://logistica/entregas/5/confirmar")), body.capture(), eq(EstadoSubDonacionResponse.class));
		assertEquals(new ConfirmarEntregaRequest("ENTREGADA", "llegó todo"), body.getValue());

		verify(caller, times(3)).postImg(eq(URI.create("http://donaciones/imagenes/estados/99")), any(MultipartFile.class), eq(String.class));
		assertEquals(0, fallidas);
	}

	@Test
	void siUnaFotoNoSeSubeLaEntregaQuedaConfirmadaYSeInformaCuantasFallaron() {
		when(caller.post(any(URI.class), any(), eq(EstadoSubDonacionResponse.class)))
				.thenReturn(new EstadoSubDonacionResponse(99L, 1L, "Entregado", "ok", null));
		MockMultipartFile mala = foto("mala.jpg");
		when(caller.postImg(any(URI.class), any(MultipartFile.class), eq(String.class))).thenAnswer(inv -> {
			if (inv.getArgument(1) == mala)
				throw new RuntimeException("media caido");
			return "ok";
		});

		int fallidas = service.confirmarEntrega(5L, null, List.of(foto("a.jpg"), mala));

		assertEquals(1, fallidas);
		verify(caller, times(2)).postImg(any(URI.class), any(MultipartFile.class), eq(String.class));
	}

	@Test
	void noRecibidaMandaElMotivoALogistica() {
		service.informarNoRecibida(5L, " El camión no llegó en el día: nadie avisó ");

		ArgumentCaptor<ConfirmarEntregaRequest> body = ArgumentCaptor.forClass(ConfirmarEntregaRequest.class);
		verify(caller).post(eq(URI.create("http://logistica/entregas/5/confirmar")), body.capture(), eq(EstadoSubDonacionResponse.class));
		assertEquals(new ConfirmarEntregaRequest("NO_RECIBIDA", "El camión no llegó en el día: nadie avisó"), body.getValue());
		verify(caller, never()).postImg(any(), any(), any());
	}

	@Test
	void noRecibidaSinMotivoNoLlegaALogistica() {
		assertThrows(BadRequestException.class, () -> service.informarNoRecibida(5L, "   "));
		verifyNoInteractions(caller);
	}
}
