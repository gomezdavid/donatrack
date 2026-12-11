package ar.edu.utn.frba.ddsi.autenticacion.domain;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

public class NecesidadTest {
    Beneficiario beneficiario;
    SubDonacion subDonacion;

    Categoria cat;
    SubCategoria sub1, sub2;
    Pedido pedido11, pedido12;

    LocalDate ahora = LocalDate.now();

    @BeforeEach
    void SetUp(){
        beneficiario = Beneficiario
                .builder()
                .ultimaDonacionRecibida(LocalDate.now().minusDays(1))
                .cantActual(0L)
                .cantAnterior(0L)
                .direccion(new Direccion("dir", null, null))
                .build();

        cat  = Categoria.builder().atributo(Atributo.NINGUNO).subCategorias(new ArrayList<>()).build();
        cat.setId(0L);
        sub1 = SubCategoria.builder().categoria(cat).build();
        sub1.setId(1L);
        sub2 = SubCategoria.builder().categoria(cat).build();
        sub2.setId(2L);

        cat.getSubCategorias().add(sub1);
        cat.getSubCategorias().add(sub2);

        subDonacion = SubDonacion.builder()
                .donacion(Donacion.builder().build())
                .estado(EstadoDonacion.Deposito)
                .subCategoria(sub1)
                .bienes(List.of(Bien.builder().cantidad(5.0).build()))
                .historial(new ArrayList<>())
                .build();
        subDonacion.getHistorial().add(HistorialEstadoDonacion.builder()
                .responsable(null)
                .timeStamp(LocalDateTime.now())
                .estado(EstadoDonacion.Deposito)
                .razon("")
                .mediaId(null)
                .build());

        pedido11 = new Pedido(sub1, 4.0, 0.0);
        pedido12 = new Pedido(sub1, 6.0, 0.0);
    }

    @Test
    void crearNecesidadNew(){

        Necesidad necesidad = new Necesidad(
                beneficiario,
                "desc",
                new ArrayList<>(),
                ahora,
                ahora.plusDays(5),
                EstadoNecesidad.enProceso
                );

        assertNotNull(necesidad);
        assertNull(necesidad.getId());
        assertEquals(beneficiario, necesidad.getBeneficiario());

        assertTrue(necesidad.getPedidos().isEmpty());

        assertEquals(ahora, necesidad.getFechaInicio());
        assertEquals(ahora.plusDays(5), necesidad.getFechaFinalizacion());

        assertEquals("desc", necesidad.getDescripcion());
    }

    @Test
    void crearNecesidadBuilder(){

        Necesidad necesidad = Necesidad.builder()
                .beneficiario(beneficiario)
                .descripcion("desc")
                .pedidos(new ArrayList<>())
                .fechaInicio(ahora)
                .fechaFinalizacion(ahora.plusDays(5))
                .estado(EstadoNecesidad.enProceso)
                .build();

        assertNotNull(necesidad);
        assertNull(necesidad.getId());
        assertEquals(beneficiario, necesidad.getBeneficiario());

        assertTrue(necesidad.getPedidos().isEmpty());

        assertEquals(ahora, necesidad.getFechaInicio());
        assertEquals(ahora.plusDays(5), necesidad.getFechaFinalizacion());

        assertEquals("desc", necesidad.getDescripcion());
    }

    @Test
    void NecesidadConPedido(){
        Necesidad necesidad = Necesidad.builder().pedidos(new ArrayList<>()).build();
        necesidad.getPedidos().add(pedido11);

        Pedido pedido = necesidad.getPedidos().getFirst();

        assertEquals(pedido11, pedido);
        assertFalse(pedido.seCumpleObjetivo());
    }

    @Test
    void obtenerPedido(){
        Necesidad necesidad = Necesidad.builder().pedidos(new ArrayList<>()).build();
        necesidad.getPedidos().add(pedido11);

        assertEquals(sub1, pedido11.getSubCategoria());
        assertTrue(necesidad.contieneSubCategoria(sub1.getId()));
        assertTrue(necesidad.getPedido(sub1.getId()).isPresent());
    }

    @Test
    void asignarSubDonacion() {
        Necesidad necesidad = Necesidad
                .builder()
                .beneficiario(beneficiario)
                .pedidos(new ArrayList<>())
                .estado(EstadoNecesidad.enProceso)
                .build();

        pedido11.setNecesidad(necesidad);
        necesidad.getPedidos().add(pedido11);

        LocalDate ultimaDonacion = beneficiario.getUltimaDonacionRecibida();
        int ultimaCantEst = subDonacion.getHistorial().size();

        pedido11.asignarSubDonacion(subDonacion);
        subDonacion.cambiarEstado(Usuario.builder().build(), EstadoDonacion.Asignado, "asignado", null, LocalDateTime.now());
        beneficiario.registrarNuevaDonacion();

        assertEquals(pedido11.getCantidadActual(), subDonacion.getCantidad());
        assertTrue(pedido11.seCumpleObjetivo());
        assertEquals(1, beneficiario.getCantActual());
        assertTrue(beneficiario.getUltimaDonacionRecibida().isAfter(ultimaDonacion));

        assertEquals(necesidad, subDonacion.getPedido().getNecesidad());
        assertEquals(EstadoDonacion.Asignado, subDonacion.getEstado());
        assertTrue(ultimaCantEst < subDonacion.getHistorial().size());
    }
}
