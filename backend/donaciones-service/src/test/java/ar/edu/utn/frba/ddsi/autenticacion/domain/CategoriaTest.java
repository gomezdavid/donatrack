package ar.edu.utn.frba.ddsi.autenticacion.domain;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;

public class CategoriaTest {


    @BeforeEach
    void SetUp(){}

    @Test
    void crearCategoriaNew(){
        Categoria categoria = new Categoria(
                "comida",
                Atributo.NINGUNO,
                new ArrayList<>()
        );

        assertNotNull(categoria);
        assertNull(categoria.getId());
        assertEquals("comida", categoria.getDescripcion());
        assertEquals(Atributo.NINGUNO, categoria.getAtributo());
        assertEquals(new ArrayList<>(), categoria.getSubCategorias());
    }

    @Test
    void crearCategoriaBuilder(){
        Categoria categoria = Categoria
                .builder()
                .descripcion("comida")
                .atributo(Atributo.NINGUNO)
                .subCategorias(new ArrayList<>())
                .build();

        assertNotNull(categoria);
        assertNull(categoria.getId());
        assertEquals(Atributo.NINGUNO, categoria.getAtributo());
        assertEquals(new ArrayList<>(), categoria.getSubCategorias());
    }

    @Test
    void TipoCategoriaCorrecto(){
        Categoria ninguno = Categoria.builder().atributo(Atributo.NINGUNO).build();
        assertFalse(ninguno.requiereEstado());
        assertFalse(ninguno.requiereVencimiento());

        Categoria uso = Categoria.builder().atributo(Atributo.USO).build();
        assertTrue(uso.requiereEstado());
        assertFalse(uso.requiereVencimiento());

        Categoria vencimiento = Categoria.builder().atributo(Atributo.VENCIMIENTO).build();
        assertFalse(vencimiento.requiereEstado());
        assertTrue(vencimiento.requiereVencimiento());
    }

    @Test
    void crearSubCategoriaNew(){
        Categoria categoria = new Categoria(
                "Comida",
                Atributo.VENCIMIENTO,
                new ArrayList<>()
        );

        SubCategoria subcategoria = new SubCategoria(
                categoria,
                "fideos",
                Unidad.GR
        );

        categoria.getSubCategorias().add(subcategoria);

        assertNotNull(subcategoria);
        assertNull(subcategoria.getId());
        assertEquals(categoria, subcategoria.getCategoria());
        assertEquals("fideos", subcategoria.getDescripcion());
        assertEquals(Unidad.GR, subcategoria.getUnidadMinima());
        assertEquals(subcategoria, categoria.getSubCategorias().getFirst());
    }

    @Test
    void crearSubCategoriaBuilder(){
        Categoria categoria = Categoria
                .builder()
                .descripcion("comida")
                .atributo(Atributo.NINGUNO)
                .subCategorias(new ArrayList<>())
                .build();

        SubCategoria subcategoria = SubCategoria
                .builder()
                .categoria(categoria)
                .descripcion("fideos")
                .unidadMinima(Unidad.GR)
                .build();

        categoria.getSubCategorias().add(subcategoria);

        assertNotNull(subcategoria);
        assertNull(subcategoria.getId());
        assertEquals(categoria, subcategoria.getCategoria());
        assertEquals("fideos", subcategoria.getDescripcion());
        assertEquals(Unidad.GR, subcategoria.getUnidadMinima());
        assertEquals(subcategoria, categoria.getSubCategorias().getFirst());
    }
}
