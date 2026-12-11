package ar.edu.utn.frba.ddsi.autenticacion.domain;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.edu.utn.frba.ddsi.donaciones.dto.donacion.BienRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.generador.SubDonacionesGenerator;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DonacionTest {
    private final Donante donante = Donante.builder().build();
    private final LocalDate ahora = LocalDate.now();

    @BeforeEach
    void SetUp(){}

    @Test
    void crearDonacionNew(){
        Donacion donacion = new Donacion(
                donante,
                null,
                ahora,
                "desc",
                new ArrayList<>()
        );

        assertNotNull(donacion);
        assertNull(donacion.getId());
        assertEquals(donante, donacion.getDonante());
        assertNull(donacion.getRepresentante());
        assertEquals(ahora, donacion.getFecha());
        assertEquals("desc", donacion.getDescripcion());
        assertEquals(new ArrayList<>(), donacion.getSubDonaciones());
    }

    @Test
    void crearDonacionBuild(){
        Donacion donacion = Donacion
                .builder()
                .donante(donante)
                .fecha(ahora)
                .descripcion("desc")
                .subDonaciones(new ArrayList<>())
                .build();

        assertNotNull(donacion);
        assertNull(donacion.getId());
        assertEquals(donante, donacion.getDonante());
        assertNull(donacion.getRepresentante());
        assertEquals(ahora, donacion.getFecha());
        assertEquals("desc", donacion.getDescripcion());
        assertEquals(new ArrayList<>(), donacion.getSubDonaciones());
    }

    @Test
    void crearBienNew(){
        Bien bien = new Bien(
                "desc",
                "media-1",
                10.0,
                0.5,
                0.5,
                null,
                null,
                null
        );

        Bien bienVencible = new Bien(
                "desc",
                "media-1",
                5.0,
                0.5,
                0.5,
                null,
                ahora,
                null
        );

        Bien bienUsado = new Bien(
                "desc",
                "media-1",
                1.0,
                0.5,
                0.5,
                null,
                null,
                EstadoUso.USADO
        );

        assertNotNull(bien);
        assertNotNull(bienVencible);
        assertNotNull(bienUsado);

        assertEquals(10.0, bien.getCantidad());
        assertEquals(5.0, bienVencible.getCantidad());
        assertEquals(1.0, bienUsado.getCantidad());


        assertEquals("desc", bien.getDescripcion());
        assertEquals("desc", bienVencible.getDescripcion());
        assertEquals("desc", bienUsado.getDescripcion());

        assertEquals("media-1", bien.getMediaId());
        assertEquals("media-1", bienVencible.getMediaId());
        assertEquals("media-1", bienUsado.getMediaId());

        assertNull(bien.getVencimiento());
        assertNull(bienUsado.getVencimiento());
        assertEquals(ahora, bienVencible.getVencimiento());

        assertNull(bien.getEstado());
        assertNull(bienVencible.getEstado());
        assertEquals(EstadoUso.USADO, bienUsado.getEstado());
    }

    @Test
    void crearBienBuild(){
        Bien bien = Bien
                .builder()
                .cantidad(1.0)
                .descripcion("desc")
                .mediaId("media-1")
                .build();

        Bien bienVencible = Bien
                .builder()
                .cantidad(1.0)
                .descripcion("desc")
                .mediaId("media-1")
                .vencimiento(ahora)
                .build();

        Bien bienUsado = Bien
                .builder()
                .cantidad(1.0)
                .descripcion("desc")
                .mediaId("media-1")
                .estado(EstadoUso.USADO)
                .build();

        assertNotNull(bien);
        assertNotNull(bienVencible);
        assertNotNull(bienUsado);

        assertEquals(1.0, bien.getCantidad());
        assertEquals(1.0, bienVencible.getCantidad());
        assertEquals(1.0, bienUsado.getCantidad());

        assertEquals("desc", bien.getDescripcion());
        assertEquals("desc", bienVencible.getDescripcion());
        assertEquals("desc", bienUsado.getDescripcion());

        assertEquals("media-1", bien.getMediaId());
        assertEquals("media-1", bienVencible.getMediaId());
        assertEquals("media-1", bienUsado.getMediaId());

        assertNull(bien.getVencimiento());
        assertNull(bienUsado.getVencimiento());
        assertEquals(ahora, bienVencible.getVencimiento());

        assertNull(bien.getEstado());
        assertNull(bienVencible.getEstado());
        assertEquals(EstadoUso.USADO, bienUsado.getEstado());
    }

    @Test
    void EstadosBienes(){
        Bien bien = Bien.builder().build();

        assertFalse(bien.estaFresco());
        assertFalse(bien.estaEnBuenEstado());

        Bien bienSinUsar = Bien.builder().estado(EstadoUso.NUEVO).build();
        Bien bienUsado   = Bien.builder().estado(EstadoUso.USADO).build();

        assertTrue(bienSinUsar.estaEnBuenEstado());
        assertFalse(bienUsado .estaEnBuenEstado());

        assertFalse(bienUsado  .estaFresco());
        assertFalse(bienSinUsar.estaFresco());

        Bien bienVencido   = Bien.builder().vencimiento(ahora).build();
        Bien bienSinVencer = Bien.builder().vencimiento(ahora.plusDays(1)).build();

        assertTrue(bienSinVencer.estaFresco());
        assertFalse(bienVencido .estaFresco());

        assertFalse(bienVencido  .estaEnBuenEstado());
        assertFalse(bienSinVencer.estaEnBuenEstado());
    }


    @Test
    void crearSubDonacionNew(){
        Donacion donacion = Donacion.builder().build();
        SubCategoria subCategoria = SubCategoria.builder().build();
        Bien bien = Bien.builder().cantidad(5.0).build();
        SubDonacion subDonacion = new SubDonacion(
                EstadoDonacion.Deposito,
                donacion,
                subCategoria,
                null,
                5.0,
                0.5,
                0.5,
                List.of(bien),
                new ArrayList<>()
        );

        assertNotNull(subDonacion);
        assertNull(subDonacion.getId());
        assertEquals(donacion, subDonacion.getDonacion());
        assertEquals(5.0, subDonacion.getCantidad());
        assertEquals(EstadoDonacion.Deposito, subDonacion.getEstado());
        assertEquals(subCategoria, subDonacion.getSubCategoria());
        assertEquals(bien, subDonacion.getBienes().getFirst());
        assertNull(subDonacion.getPedido());
        assertEquals(new ArrayList<>(), subDonacion.getHistorial());
    }

    @Test
    void crearSubDonacionBuild(){
        Donacion donacion = Donacion.builder().build();
        SubCategoria subCategoria = SubCategoria.builder().build();
        Bien bien = Bien.builder().cantidad(5.0).build();

        SubDonacion subDonacion = SubDonacion
                .builder()
                .donacion(donacion)
                .estado(EstadoDonacion.Deposito)
                .subCategoria(subCategoria)
                .bienes(List.of(bien))
                .historial(new ArrayList<>())
                .build();

        assertNotNull(subDonacion);
        assertNull(subDonacion.getId());
        assertEquals(donacion, subDonacion.getDonacion());
        assertEquals(5.0, subDonacion.getCantidad());
        assertEquals(EstadoDonacion.Deposito, subDonacion.getEstado());
        assertEquals(subCategoria, subDonacion.getSubCategoria());
        assertEquals(bien, subDonacion.getBienes().getFirst());
        assertNull(subDonacion.getPedido());
        assertEquals(new ArrayList<>(), subDonacion.getHistorial());
    }

    @Test
    void disponibilidadSubDonacion(){
        SubDonacion subDisponible = SubDonacion.builder().estado(EstadoDonacion.Deposito).build();
        SubDonacion subAsignado = SubDonacion.builder().estado(EstadoDonacion.Asignado).build();
        SubDonacion subListoEntrega = SubDonacion.builder().estado(EstadoDonacion.ListoEntrega).build();
        SubDonacion subEnTraslado = SubDonacion.builder().estado(EstadoDonacion.EnTraslado).build();
        SubDonacion subEntregado = SubDonacion.builder().estado(EstadoDonacion.Entregado).build();
        SubDonacion subEntregaFallida = SubDonacion.builder().estado(EstadoDonacion.EntregaFallida).build();

        assertTrue(subDisponible.estaDisponible());

        assertFalse(subAsignado.estaDisponible());
        assertFalse(subListoEntrega.estaDisponible());
        assertFalse(subEnTraslado.estaDisponible());
        assertFalse(subEntregado.estaDisponible());
        assertFalse(subEntregaFallida.estaDisponible());
    }

    @Test
    void cambioEstado(){
        // para pasar a asignado tiene que estar en un pedido
        SubDonacion subdonacion = SubDonacion
                .builder()
                .estado(EstadoDonacion.Deposito)
                .pedido(new Pedido(null, 10.0, 0.0))
                .historial(new ArrayList<>())
                .build();

        assertEquals(EstadoDonacion.Deposito, subdonacion.getEstado());
        assertTrue(subdonacion.getHistorial().isEmpty());

        subdonacion.cambiarEstado(Usuario.builder().build(), EstadoDonacion.Asignado, "razón", "media-1", LocalDateTime.now());

        assertFalse(subdonacion.getHistorial().isEmpty());

        HistorialEstadoDonacion estado = subdonacion.getHistorial().getFirst();

        assertNotNull(estado);
        assertEquals(EstadoDonacion.Asignado, estado.getEstado());
        assertEquals("razón", estado.getRazon());
        assertEquals("media-1", estado.getMediaId());
        assertNotNull(estado.getTimeStamp());

        assertEquals(subdonacion.getEstado(), estado.getEstado());
    }

    @Test
    void posiblesCombinacionesBienes(){
        Categoria vencible = Categoria.builder().atributo(Atributo.VENCIMIENTO).build();
        Categoria usable   = Categoria.builder().atributo(Atributo.USO        ).build();
        Categoria normal   = Categoria.builder().atributo(null                ).build();

        Bien bienVencible1 = Bien.builder().vencimiento(ahora).build();
        Bien bienVencible2 = Bien.builder().vencimiento(ahora.plusDays(1)).build();
        Bien bienUsable1 = Bien.builder().estado(EstadoUso.NUEVO).build();
        Bien bienUsable2 = Bien.builder().estado(EstadoUso.USADO).build();
        Bien bienNormal   = Bien.builder().build();

        assertTrue(Bien.sePuedenCombinar(bienVencible1, bienVencible1, vencible));
        assertFalse(Bien.sePuedenCombinar(bienVencible1, bienVencible2, vencible));

        assertTrue(Bien.sePuedenCombinar(bienUsable1, bienUsable1, usable));
        assertFalse(Bien.sePuedenCombinar(bienUsable1, bienUsable2, usable));

        assertTrue(Bien.sePuedenCombinar(bienNormal, bienNormal, normal));
    }

    @Test
    void combinarSubDonaciones() {
        Categoria vencible = Categoria.builder().atributo(Atributo.VENCIMIENTO).build();
        SubCategoria ven = SubCategoria.builder().categoria(vencible).build();
        ven.setId(1L);

        BienRequestCreate bienCombinable1 = new BienRequestCreate(1L, null, "b1", 1.0, 0.5, 0.5, null, ahora);
        BienRequestCreate bienCombinable2 = new BienRequestCreate(1L, null, "b2", 2.0, 0.5, 0.5, null, ahora);
        BienRequestCreate bienNoCombinable = new BienRequestCreate(1L, null, "b3", 7.0, 0.5, 0.5, null, ahora.plusDays(1));

        Donacion donacion = Donacion.builder().donante(Donante.builder().build()).build();
        SubDonacionesGenerator.crearSubDonaciones(donacion, List.of(bienCombinable1, bienCombinable2, bienNoCombinable), Map.of(1L, ven));

        assertEquals(2, donacion.getSubDonaciones().size());

        SubDonacion sub1 = donacion.getSubDonaciones().getFirst();
        SubDonacion sub2 = donacion.getSubDonaciones().getLast();

        assertEquals(2, sub1.getBienes().size());
        assertEquals(1, sub2.getBienes().size());

        assertEquals(3.0, sub1.getCantidad());
        assertEquals(7.0, sub2.getCantidad());
    }
}
