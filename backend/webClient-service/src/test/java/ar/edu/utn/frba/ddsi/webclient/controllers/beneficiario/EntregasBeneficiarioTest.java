package ar.edu.utn.frba.ddsi.webclient.controllers.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.EstadoSubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.UbicacionResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class EntregasBeneficiarioTest {

	private static final URI CONFIRMAR = URI.create("http://localhost:8083/entregas/7/confirmar");
	private static final BeneficiarioResponse COMEDOR = new BeneficiarioResponse(3L, "COMEDOR", "Comedor Los Pibes",
			new DireccionDTO("Av. Siempreviva 742", -34.6, -58.4), null);

	@Autowired
	private WebApplicationContext context;

	@MockitoBean
	private ClientApiCaller caller;

	@MockitoBean
	private ServerApiCaller serverApiCaller;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context)
				.defaultRequest(get("/").sessionAttr("rol", "BENEFICIARIO").sessionAttr("beneficiario", COMEDOR))
				.build();
	}

	private static MockMultipartFile foto(String nombre) {
		return new MockMultipartFile("fotoEntrega", nombre, "image/jpeg", new byte[]{1, 2, 3});
	}

	@Test
	void elLinkDeNoRecibidaAbreElFormularioConElCodigoCargado() throws Exception {
		mockMvc.perform(get("/beneficiario/confirmar").param("codigo", "7").param("opcion", "no-recibida"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("action=\"/beneficiario/confirmar/no-recibida\"")))
				.andExpect(content().string(containsString("name=\"motivo\"")))
				.andExpect(content().string(containsString("value=\"7\"")));
	}

	@Test
	void noRecibidaMandaElMotivoYElDetalleComoJustificacion() throws Exception {
		mockMvc.perform(post("/beneficiario/confirmar/no-recibida")
						.param("codigoDonacion", "7")
						.param("motivo", "Otro motivo")
						.param("detalle", "Nadie tocó el timbre"))
				.andExpect(redirectedUrl("/beneficiario/confirmar"))
				.andExpect(flash().attribute("successMessage", containsString("#7 no llegó")));

		verify(caller).post(eq(CONFIRMAR),
				eq(new ConfirmarEntregaRequest("NO_RECIBIDA", "Otro motivo: Nadie tocó el timbre")),
				eq(EstadoSubDonacionResponse.class));
	}

	@Test
	void siLaEntregaNoEstaEnCaminoSeExplicaElRechazo() throws Exception {
		when(caller.post(any(URI.class), any(), eq(EstadoSubDonacionResponse.class)))
				.thenThrow(new BadRequestException("estado invalido"));

		mockMvc.perform(post("/beneficiario/confirmar/no-recibida")
						.param("codigoDonacion", "7")
						.param("motivo", "El camión no llegó en el día"))
				.andExpect(redirectedUrl("/beneficiario/confirmar?opcion=no-recibida&codigo=7"))
				.andExpect(flash().attribute("errorMessage", containsString("no está en camino")));
	}

	@Test
	void sinMotivoNoSeLlamaALogistica() throws Exception {
		mockMvc.perform(post("/beneficiario/confirmar/no-recibida").param("codigoDonacion", "7"))
				.andExpect(redirectedUrl("/beneficiario/confirmar?opcion=no-recibida&codigo=7"))
				.andExpect(flash().attribute("errorMessage", "Contanos qué pasó con la entrega."));

		verifyNoInteractions(caller);
	}

	@Test
	void confirmarConVariasFotosLasSubeTodasAlCambioDeEstado() throws Exception {
		when(caller.post(any(URI.class), any(), eq(EstadoSubDonacionResponse.class)))
				.thenReturn(new EstadoSubDonacionResponse(99L, 3L, "Entregado", "ok", null));

		mockMvc.perform(multipart("/beneficiario/confirmar")
						.file(foto("a.jpg"))
						.file(foto("b.jpg"))
						.param("codigoDonacion", "7")
						.param("comentario", "Llegó todo bien"))
				.andExpect(redirectedUrl("/beneficiario/confirmar"))
				.andExpect(flash().attribute("successMessage", containsString("confirmada")));

		verify(caller).post(eq(CONFIRMAR),
				eq(new ConfirmarEntregaRequest("ENTREGADA", "Llegó todo bien")),
				eq(EstadoSubDonacionResponse.class));
		verify(caller, times(2)).postImg(eq(URI.create("http://localhost:8080/imagenes/estados/99")),
				any(MultipartFile.class), eq(String.class));
	}

	@Test
	void confirmarSinFotosNoConfirma() throws Exception {
		mockMvc.perform(multipart("/beneficiario/confirmar").param("codigoDonacion", "7"))
				.andExpect(redirectedUrl("/beneficiario/confirmar?codigo=7"))
				.andExpect(flash().attribute("errorMessage", "Subí al menos una foto de la entrega."));

		verify(caller, never()).post(any(URI.class), any(), eq(EstadoSubDonacionResponse.class));
	}

	@Test
	@SuppressWarnings("unchecked")
	void elInicioListaLosCamionesConVelocidadYLinksParaResponder() throws Exception {
		CamionResponse camion = new CamionResponse(1L, 10L, "AB123CD", 2.5, 10.0, 1000.0, "OCUPADO");
		EntregaResponse entrega = new EntregaResponse(7L, "X1", "Av. Siempreviva 742", -34.6, -58.4,
				1.0, 0.1, 20.0, "EN_TRASLADO", camion, null);
		SubDonacionResponse sub = new SubDonacionResponse(7L, 1L, 2L, new SubCategoriaResponse(3L, 1L, "Arroz", "KG"),
				"EnTraslado", LocalDate.of(2026, 12, 1), 20.0, 1.0, 0.1, null, null, 10L, "Ana Perez", null, 3L, null, null);
		UbicacionResponse ubicacion = new UbicacionResponse(camion, -34.605, -58.405, 41.6, LocalDateTime.of(2026, 12, 9, 10, 30));

		when(caller.get(any(URI.class), any(ParameterizedTypeReference.class))).thenAnswer(inv -> {
			String path = inv.getArgument(0, URI.class).getPath();
			if (path.endsWith("/entregas"))
				return new Pagina<>(List.of(entrega), 0, 50, 1);
			if (path.endsWith("/donaciones/subdonaciones"))
				return new Pagina<>(List.of(sub), 0, 50, 1);
			if (path.endsWith("/ubicacion"))
				return new Pagina<>(List.of(ubicacion), 0, 50, 1);
			return new Pagina<>(List.of(), 0, 50, 0);
		});

		mockMvc.perform(get("/beneficiario"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("truck-list")))
				.andExpect(content().string(containsString("42 km/h")))
				.andExpect(content().string(containsString("Velocidad: 42 km/h")))
				.andExpect(content().string(containsString("href=\"/beneficiario/confirmar?codigo=7\"")))
				.andExpect(content().string(containsString("href=\"/beneficiario/confirmar?codigo=7&amp;opcion=no-recibida\"")));
	}
}
