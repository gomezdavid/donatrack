package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.SeguimientoCamionResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class SeguimientoControllerTest {

	private static final LocalDateTime AHORA = LocalDateTime.of(2026, 12, 9, 10, 30);
	private static final CamionResponse CAMION = new CamionResponse(1L, 10L, "AB123CD", 2.5, 10.0, 1000.0, "OCUPADO");

	@Autowired
	private WebApplicationContext context;

	@MockitoBean
	private ClientApiCaller caller;

	@MockitoBean
	private ServerApiCaller serverApiCaller;

	private MockMvc mockMvc;

	@BeforeEach
	void setUp() {
		mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
	}

	@SuppressWarnings("unchecked")
	private void logisticaResponde() {
		SeguimientoCamionResponse seguimiento = new SeguimientoCamionResponse(
				CAMION,
				new SeguimientoCamionResponse.Posicion(-34.605, -58.405, 42.0, AHORA),
				new SeguimientoCamionResponse.Ruta(4L, "EN_CURSO", AHORA.minusHours(1), AHORA.plusHours(2), 12.5, 1, 3, 2,
						List.of(
								new SeguimientoCamionResponse.Parada(1, 7L, "Calle 1", -34.6, -58.4, AHORA, "ENTREGADA"),
								new SeguimientoCamionResponse.Parada(2, 8L, "Calle 2", -34.61, -58.41, AHORA, "EN_TRASLADO"),
								new SeguimientoCamionResponse.Parada(3, 9L, "Calle 3", -34.62, -58.42, AHORA, "EN_TRASLADO")
						)));
		EntregaResponse noRecibida = new EntregaResponse(12L, "X1", "Av. Siempreviva 742", -34.6, -58.4,
				1.0, 0.1, 20.0, "NO_RECIBIDA", CAMION, "No había nadie para recibirla: estaba cerrado");

		when(caller.get(any(URI.class), any(ParameterizedTypeReference.class))).thenAnswer(inv -> {
			String path = inv.getArgument(0, URI.class).getPath();
			if (path.endsWith("/camiones/seguimiento"))
				return new Pagina<>(List.of(seguimiento), 0, 50, 1);
			if (path.endsWith("/entregas"))
				return new Pagina<>(List.of(noRecibida), 0, 50, 1);
			return new Pagina<>(List.of(), 0, 50, 0);
		});
	}

	@Test
	void elLinkDelMailLlevaACadaUnoASuMapaDeSeguimiento() throws Exception {
		mockMvc.perform(get("/acceso/seguimiento"))
				.andExpect(redirectedUrl("/acceso/login"));
		mockMvc.perform(get("/acceso/seguimiento").sessionAttr("rol", "BENEFICIARIO"))
				.andExpect(redirectedUrl("/beneficiario"));
		mockMvc.perform(get("/acceso/seguimiento").sessionAttr("rol", "DONANTE"))
				.andExpect(redirectedUrl("/donante"));
		mockMvc.perform(get("/acceso/seguimiento").sessionAttr("rol", "ADMINISTRADOR"))
				.andExpect(redirectedUrl("/admin/seguimiento"));
	}

	@Test
	@SuppressWarnings("unchecked")
	void elDashboardMuestraCadaCamionConSuRutaYLasEntregasNoRecibidas() throws Exception {
		logisticaResponde();

		mockMvc.perform(get("/admin/seguimiento").sessionAttr("rol", "ADMINISTRADOR"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("AB123CD")))
				.andExpect(content().string(containsString("Ruta #4 · En curso")))
				.andExpect(content().string(containsString("1 de 3 paradas · próxima: 2")))
				.andExpect(content().string(containsString("42 km/h")))
				.andExpect(content().string(containsString("No había nadie para recibirla: estaba cerrado")))
				.andExpect(content().string(containsString("/admin/seguimiento/camiones")))
				.andExpect(content().string(containsString("Seguimiento de camiones")));

		verify(caller).get(
				argThat(uri -> uri.getPath().endsWith("/entregas") && uri.getQuery().contains("estado=NO_RECIBIDA")),
				any(ParameterizedTypeReference.class));
	}

	@Test
	void elRefrescoDelMapaDevuelvePosicionVelocidadYAvance() throws Exception {
		logisticaResponde();

		mockMvc.perform(get("/admin/seguimiento/camiones").sessionAttr("rol", "ADMINISTRADOR"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].patente").value("AB123CD"))
				.andExpect(jsonPath("$[0].estado").value("En ruta"))
				.andExpect(jsonPath("$[0].velocidad").value(42.0))
				.andExpect(jsonPath("$[0].latitud").value(-34.605))
				.andExpect(jsonPath("$[0].ultimaActualizacion").value("2026-12-09T10:30:00"))
				.andExpect(jsonPath("$[0].ruta.avance").value(33))
				.andExpect(jsonPath("$[0].ruta.proximaParada").value(2))
				.andExpect(jsonPath("$[0].ruta.paradas.length()").value(3))
				.andExpect(jsonPath("$[0].ruta.paradas[0].estado").value("Entregada"));
	}

	@Test
	@SuppressWarnings("unchecked")
	void siLogisticaEstaCaidaElDashboardIgualCargaYElRefrescoAvisa() throws Exception {
		when(caller.get(any(URI.class), any(ParameterizedTypeReference.class)))
				.thenThrow(new ServerDownException("logistica caido"));

		mockMvc.perform(get("/admin/seguimiento").sessionAttr("rol", "ADMINISTRADOR"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("No hay camiones activos para mostrar.")));

		mockMvc.perform(get("/admin/seguimiento/camiones").sessionAttr("rol", "ADMINISTRADOR"))
				.andExpect(status().isServiceUnavailable());
	}
}
