package ar.edu.utn.frba.ddsi.autenticacion.domain;

import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.PuntajeResponse;
import ar.edu.utn.frba.ddsi.donaciones.dto.asignacion.RankingResponse;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Coincidencia;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Puntaje;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Ranking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.mapper.RankingMapper;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class RankingMapperTest {

    @Test
    void enriqueceElRankingConPedidoBeneficiarioYSubDonacion() {
        Categoria categoria = Categoria.builder().descripcion("Alimentos").atributo(Atributo.VENCIMIENTO).build();
        categoria.setId(1L);

        SubCategoria subCategoria = SubCategoria.builder()
                .descripcion("Fideos secos")
                .categoria(categoria)
                .unidadMinima(Unidad.KG)
                .build();
        subCategoria.setId(1L);

        Beneficiario beneficiario = Beneficiario.builder()
                .tipoEntidad(TipoEntidad.COMEDOR)
                .razonSocial("Comedor Esperanza")
                .direccion(new Direccion("Av. Siempreviva 742", null, null))
                .build();
        beneficiario.setId(1L);

        Pedido pedido = new Pedido(subCategoria, 100.0, 0.0);
        pedido.setId(99L);

        Necesidad necesidad = Necesidad.builder()
                .beneficiario(beneficiario)
                .descripcion("Fideos para el comedor semanal")
                .pedidos(new ArrayList<>(List.of(pedido)))
                .fechaInicio(LocalDate.now())
                .build();
        necesidad.setId(7L);
        pedido.setNecesidad(necesidad);

        Donante donante = Donante.builder()
                .tipoDonante(TipoDonante.HUMANO)
                .nombre("Juan")
                .apellido("Pérez")
                .build();
        donante.setId(3L);

        SubDonacion subDonacion = SubDonacion.builder()
                .subCategoria(subCategoria)
                .cantidad(50.0)
                .estado(EstadoDonacion.Deposito)
                .build();
        subDonacion.setId(1L);

        Donacion donacion = Donacion.builder().donante(donante).subDonaciones(new ArrayList<>(List.of(subDonacion))).build();
        donacion.setId(1L);
        subDonacion.setDonacion(donacion);

        Coincidencia coincidencia = new Coincidencia(
                subDonacion,
                null,
                new ArrayList<>(List.of(Puntaje.builder().necesidad(necesidad).puntaje(0.8).build())),
                TipoAlgoritmo.PRIORIDAD_SUBATENDIDOS
        );
        Ranking ranking = new Ranking(subDonacion, new ArrayList<>(List.of(coincidencia)));

        RankingResponse response = RankingMapper.toResponse(ranking);

        assertNotNull(response);
        assertEquals(1L, response.subdonacionId());
        assertEquals("Fideos secos", response.subCategoria());
        assertEquals("KG", response.unidad());
        assertEquals(50.0, response.cantidad());
        assertEquals("Juan Pérez", response.donanteNombre());

        List<PuntajeResponse> coincidencias = response.coincidencias();
        assertEquals(1, coincidencias.size());
        PuntajeResponse puntaje = coincidencias.getFirst();
        assertEquals(7L, puntaje.necesidadId());
        assertEquals(99L, puntaje.pedidoId());
        assertEquals("Fideos para el comedor semanal", puntaje.necesidadDescripcion());
        assertEquals("Comedor Esperanza", puntaje.beneficiarioNombre());
        assertEquals(0.8, puntaje.puntaje());

        assertNotNull(response.asignacionesAlgoritmos());
        assertEquals(1, response.asignacionesAlgoritmos().elementos().size());
        var porAlgoritmo = response.asignacionesAlgoritmos().elementos().getFirst();
        assertEquals(TipoAlgoritmo.PRIORIDAD_SUBATENDIDOS, porAlgoritmo.algoritmo());
        assertEquals(1, porAlgoritmo.necesidades().size());
        assertEquals(7L, porAlgoritmo.necesidades().getFirst().necesidadId());
    }
}
