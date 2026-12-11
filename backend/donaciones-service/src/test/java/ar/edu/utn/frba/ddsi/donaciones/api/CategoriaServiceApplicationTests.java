package ar.edu.utn.frba.ddsi.donaciones.api;

import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.CategoriaRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.CategoriaResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.SubCategoriaRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.dto.categoria.SubCategoriaResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.categoria.CategoriasRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
public class CategoriaServiceApplicationTests {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private CategoriasRepository categoriasRepository;

    @Autowired
    private ObjectMapper mapper;

    private MockMvc mockMvc;

    private Categoria categoria;

    @BeforeEach
    void setUp(){
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
        SesionDePrueba.comoAdministrador();


        categoria = categoriasRepository.save(
                Categoria.builder()
                        .descripcion("Ropa")
                        .atributo(Atributo.USO)
                        .subCategorias(new ArrayList<>())
                        .build()
        );
    }

    @AfterEach
    void cerrarSesion() {
        SesionDePrueba.cerrar();
    }

    @Test
    void crear_categoria() throws Exception {

        CategoriaRequestCreate request = new CategoriaRequestCreate("Alimentos", Atributo.VENCIMIENTO);

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders
                                .post("/categorias")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andReturn();

        CategoriaResponse response = mapper.readValue(
                result.getResponse().getContentAsString(),
                CategoriaResponse.class
        );

        assertEquals("Alimentos", response.descripcion());
        assertEquals(Atributo.VENCIMIENTO, response.atributo());

        Categoria categoria = categoriasRepository.findById(response.id()).orElseThrow();

        assertEquals("Alimentos", categoria.getDescripcion());
        assertEquals(Atributo.VENCIMIENTO, categoria.getAtributo());
    }

    @Test
    void crear_subcategoria() throws Exception {
        SubCategoriaRequestCreate request = new SubCategoriaRequestCreate("Remeras", Unidad.UNIDADES);

        MvcResult result = mockMvc.perform(
                        MockMvcRequestBuilders
                                .post("/categorias/{id}/subcategorias", categoria.getId())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(mapper.writeValueAsString(request))
                )
                .andExpect(status().isCreated())
                .andReturn();

        SubCategoriaResponse response =
                mapper.readValue(
                        result.getResponse().getContentAsString(),
                        SubCategoriaResponse.class
                );

        assertEquals("Remeras", response.descripcion());
        assertEquals(Unidad.UNIDADES, response.unidad());

        Categoria actualizada = categoriasRepository.findById(categoria.getId()).orElseThrow();

        assertEquals(1, actualizada.getSubCategorias().size());

        SubCategoria sub = actualizada.getSubCategorias().getFirst();

        assertEquals("Remeras", sub.getDescripcion());
        assertEquals(Unidad.UNIDADES, sub.getUnidadMinima());
    }
}
