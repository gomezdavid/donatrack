package ar.edu.utn.frba.ddsi.autenticacion.domain;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Rubro;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoOrganizacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import java.time.LocalDate;
import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mockStatic;

public class DonanteTest {
    @Test
    void crearDonanteHumano() {
        Usuario usuario = Usuario.builder().username("juan@mail.com").contrasena("123456").permisos(new ArrayList<>()).build();
        LocalDate fecha = LocalDate.of(2000, 1, 1);
        
        Donante donante = Donante
                .builder()
                .nombre("nombre")
                .apellido("apellido")
                .fechaNacimiento(fecha)
                .genero("masculino")
                .tipoDonante(TipoDonante.HUMANO)
                .direccion(new Direccion("direccion", null, null))
                .documento("123456789")
                .usuario(usuario)
                .build();


        assertNotNull(donante);
        assertEquals("nombre", donante.getNombre());
        assertEquals("apellido", donante.getApellido());
        assertEquals(fecha, donante.getFechaNacimiento());
        assertEquals("masculino", donante.getGenero());
        assertEquals(TipoDonante.HUMANO, donante.getTipoDonante());
        assertEquals("direccion", donante.getDireccion().getDireccion());
        assertEquals("123456789", donante.getDocumento());
        assertEquals(usuario, donante.getUsuario());
    }

    @Test
    void crearDonanteJuridico() {
        Usuario usuario = Usuario.builder().username("empresaGrande@mail.com").contrasena("123456").permisos(new ArrayList<>()).build();
        Donante donante = Donante
                .builder()
                .razonSocial("empresa")
                .tipoOrganizacion(TipoOrganizacion.EMPRESA)
                .rubro(Rubro.ALIMENTO)
                .representantes(new ArrayList<>())
                .tipoDonante(TipoDonante.JURIDICO)
                .direccion(new Direccion("direccion", null, null))
                .documento("123456789")
                .usuario(usuario)
                .build();


        assertNotNull(donante);
        assertEquals("empresa", donante.getRazonSocial());
        assertEquals(TipoOrganizacion.EMPRESA, donante.getTipoOrganizacion());
        assertEquals(Rubro.ALIMENTO, donante.getRubro());
        assertEquals(TipoDonante.JURIDICO, donante.getTipoDonante());
        assertEquals(new ArrayList<>(), donante.getRepresentantes());
        assertEquals("direccion", donante.getDireccion().getDireccion());
        assertEquals("123456789", donante.getDocumento());
        assertEquals(usuario, donante.getUsuario());
    }

    @Test
    void edadDonante(){
        LocalDate fechaNac = LocalDate.of(2000, 1, 1);
        LocalDate fechaAct = LocalDate.of(2026, 1, 2);

        Donante humano = Donante
                .builder()
                .tipoDonante(TipoDonante.HUMANO)
                .fechaNacimiento(fechaNac)
                .build();
        Donante juridico = Donante
                .builder()
                .tipoDonante(TipoDonante.JURIDICO)
                .build();

        try (MockedStatic<LocalDate> mocked = mockStatic(LocalDate.class)) {
            mocked.when(LocalDate::now).thenReturn(fechaAct);
            assertEquals(26, humano.getEdad());
            assertNull(juridico.getEdad());
        }
    }

    @Test
    void representantesDonante() throws Exception{
        Donante humano   = Donante
                .builder()
                .tipoDonante(TipoDonante.HUMANO)
                .build();
        humano.setId(1L);
        Donante juridico = Donante
                .builder()
                .tipoDonante(TipoDonante.JURIDICO)
                .representantes(new ArrayList<>())
                .build();
        juridico.setId(2L);

        assertTrue(juridico.getRepresentantes().isEmpty());

        juridico.agregarRepresentante(humano);

        assertFalse(juridico.getRepresentantes().isEmpty());
        assertEquals(humano, juridico.getRepresentantes().getFirst());

        assertDoesNotThrow(() -> juridico.validarRepresentante(humano));

        juridico.quitarRepresentante(humano);

        assertTrue(juridico.getRepresentantes().isEmpty());
        assertThrows(BusinessException.class, ()->juridico.validarRepresentante(humano));
    }
}
