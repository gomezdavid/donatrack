package ar.edu.utn.frba.ddsi.webclient.controllers;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.graphql.RespuestaGraphQL;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ServerApiCaller;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class ConsultasAdminControllerTest {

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
                .defaultRequest(get("/").sessionAttr("rol", "ADMINISTRADOR"))
                .build();
    }

    @SuppressWarnings("unchecked")
    @Test
    void soloSePidenLasColumnasTildadasYElFiltroViajaEnVariables() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class)))
                .thenReturn(new RespuestaGraphQL(Map.of("entregas", Map.of(
                        "numeroPag", 0, "tamanoPag", 10, "totalPag", 3,
                        "elementos", List.of(Map.of("id", "3", "camion", Map.of("patente", "AA123BB"))))), null));

        mockMvc.perform(get("/admin/consultas")
                        .param("fuente", "entregas")
                        .param("columnas", "id", "camion", "{ __schema { types { name } } }")
                        .param("estado", "PENDIENTE")
                        .param("texto", "mozart"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("AA123BB")))
                // la paginacion mantiene columnas y filtros
                .andExpect(content().string(containsString("columnas=id&amp;columnas=camion&amp;estado=PENDIENTE")));

        ArgumentCaptor<URI> uri = ArgumentCaptor.forClass(URI.class);
        ArgumentCaptor<Object> cuerpo = ArgumentCaptor.forClass(Object.class);
        verify(caller).post(uri.capture(), cuerpo.capture(), any(ParameterizedTypeReference.class));

        assertTrue(uri.getValue().toString().endsWith("/graphql"));
        Map<String, Object> enviado = (Map<String, Object>) cuerpo.getValue();
        String consulta = (String) enviado.get("query");
        // las columnas tildadas y nada mas (lo que no esta en el catalogo se descarta)
        assertTrue(consulta.contains("elementos { id camion { patente } }"), consulta);
        assertFalse(consulta.contains("direccion"), consulta);
        assertFalse(consulta.contains("__schema"), consulta);
        // el texto del usuario no se pega en la consulta: va como variable
        assertFalse(consulta.contains("mozart"), consulta);
        Map<String, Object> variables = (Map<String, Object>) enviado.get("variables");
        assertEquals(Map.of("estado", "PENDIENTE", "texto", "mozart"), variables.get("filtro"));
    }

    @SuppressWarnings("unchecked")
    @Test
    void siGraphQLDevuelveErroresSeMuestraElMotivo() throws Exception {
        when(caller.post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class)))
                .thenReturn(new RespuestaGraphQL(null, List.of(new RespuestaGraphQL.ErrorGraphQL(
                        "Tu rol no puede consultar entregas.", Map.of("classification", "FORBIDDEN")))));

        mockMvc.perform(get("/admin/consultas").param("fuente", "entregas"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("No tenés permiso para hacer esta consulta.")));
    }

    @SuppressWarnings("unchecked")
    @Test
    void unaFechaInvalidaNoLlegaAlServicio() throws Exception {
        mockMvc.perform(get("/admin/consultas").param("fechaDesde", "31/12/2026"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("La fecha desde no es válida.")));

        verify(caller, never()).post(any(URI.class), any(Object.class), any(ParameterizedTypeReference.class));
    }
}
