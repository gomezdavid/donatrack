package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.DireccionDTO;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ResourceNotFoundException;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class MapaPublicoTest {

	private static final SubCategoriaResponse ARROZ = new SubCategoriaResponse(3L, 1L, "Arroz", "KG");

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

	private static SubDonacionResponse entregada(Long id, Long beneficiarioId) {
		return new SubDonacionResponse(id, 1L, 2L, ARROZ, "Entregado", LocalDate.of(2026, 11, 20),
				20.0, 1.0, 0.1, null, null, 10L, "Ana Perez", null, beneficiarioId, null, null);
	}

	@Test
	@SuppressWarnings("unchecked")
	void elMapaMuestraSoloLasEntidadesQueRecibieronConElDetalleDeCadaEntrega() throws Exception {
		BeneficiarioResponse comedor = new BeneficiarioResponse(3L, "COMEDOR", "Comedor Los Pibes",
				new DireccionDTO("Av. Siempreviva 742", -34.6, -58.4), null);
		List<URI> pedidos = new ArrayList<>();

		// dos paginas de entregadas: antes se cortaba en 150 y se perdian marcadores
		when(serverApiCaller.get(any(URI.class), any(ParameterizedTypeReference.class))).thenAnswer(inv -> {
			URI uri = inv.getArgument(0);
			pedidos.add(uri);
			if (uri.getPath().endsWith("/donaciones/subdonaciones"))
				return uri.getQuery().contains("page=0")
						? new Pagina<>(List.of(entregada(7L, 3L), entregada(9L, null)), 0, 200, 2)
						: new Pagina<>(List.of(entregada(8L, 3L)), 1, 200, 2);
			if (uri.getPath().endsWith("/beneficiarios"))
				return new Pagina<>(List.of(comedor), 0, 50, 1);
			return new Pagina<>(List.of(), 0, 50, 0);
		});

		mockMvc.perform(get("/mapa"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("Comedor Los Pibes")))
				.andExpect(content().string(containsString("Av. Siempreviva 742")))
				.andExpect(content().string(containsString("Donaciones recibidas: 2")))
				.andExpect(content().string(containsString("data-fotos-url=\"/galeria/imagen/7/fotos\"")))
				.andExpect(content().string(containsString("data-fotos-url=\"/galeria/imagen/8/fotos\"")))
				.andExpect(content().string(containsString("leaflet.markercluster")))
				.andExpect(content().string(not(containsString("truck-list"))));

		// solo se piden las entidades que tienen entregas
		URI beneficiarios = pedidos.stream().filter(u -> u.getPath().endsWith("/beneficiarios")).findFirst().orElseThrow();
		assertEquals("ids=3&size=50", beneficiarios.getQuery());
	}

	@Test
	@SuppressWarnings("unchecked")
	void sinEntregasNoSePidenEntidades() throws Exception {
		when(serverApiCaller.get(any(URI.class), any(ParameterizedTypeReference.class)))
				.thenReturn(new Pagina<>(List.of(), 0, 200, 0));

		mockMvc.perform(get("/mapa"))
				.andExpect(status().isOk())
				.andExpect(content().string(not(containsString("data-casa"))));
	}

	@Test
	@SuppressWarnings("unchecked")
	void laCantidadDeFotosDeUnaEntregaSaleDeDonaciones() throws Exception {
		when(serverApiCaller.get(any(URI.class), any(ParameterizedTypeReference.class)))
				.thenReturn(List.of("media-1", "media-2", "media-3"));

		mockMvc.perform(get("/galeria/imagen/7/fotos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cantidad").value(3));
	}

	@Test
	@SuppressWarnings("unchecked")
	void unaEntregaSinFotosDevuelveCero() throws Exception {
		when(serverApiCaller.get(any(URI.class), any(ParameterizedTypeReference.class)))
				.thenThrow(new ResourceNotFoundException("no existe"));

		mockMvc.perform(get("/galeria/imagen/7/fotos"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.cantidad").value(0));
	}

	@Test
	void cadaFotoSeSirveConSuTipoYCache() throws Exception {
		when(serverApiCaller.getBytes(any(URI.class)))
				.thenReturn(ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG).body(new byte[]{1, 2, 3}));

		mockMvc.perform(get("/galeria/imagen/7/fotos/1"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG))
				.andExpect(header().string("Cache-Control", containsString("max-age=3600")));
	}

	@Test
	void unaFotoQueNoExisteEs404() throws Exception {
		when(serverApiCaller.getBytes(any(URI.class))).thenThrow(new ResourceNotFoundException("no existe"));

		mockMvc.perform(get("/galeria/imagen/7/fotos/5"))
				.andExpect(status().isNotFound());
	}
}
