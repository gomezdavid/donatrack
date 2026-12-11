package ar.edu.utn.frba.ddsi.autenticacion.domain;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoCompatibilidadSemantica;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos.AlgoritmoPrioridad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.TipoEntidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Atributo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Categoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.Unidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.*;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.TipoDonante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Direccion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.usuario.Usuario;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.BeneficiariosRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.donacion.DonacionesRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.necesidad.NecesidadesRepository;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class AsignadorTest {

    private Bien bien(String desc) {
        return Bien.builder()
                .descripcion(desc)
                .build();
    }

    @Mock
    private DonacionesRepository donacionesRepository;

    @Mock
    private NecesidadesRepository necesidadesRepository;

    @Mock
    private BeneficiariosRepository beneficiariosRepository;

    @Mock
    private AlgoritmoCompatibilidadSemantica semantico;

    @Mock
    private AlgoritmoPrioridad prioridad;

    private Categoria categoriaAlimentos;
    private SubCategoria subCategoriaFideos;
    private SubCategoria subCategoriaArroz;

    private Beneficiario beneficiario1;
    private Beneficiario beneficiario2;

    private Necesidad necesidadFideos;
    private Necesidad necesidadArroz;
    private Necesidad necesidadFideosB2;

    private SubDonacion subDonacionFideos;
    private SubDonacion subDonacionArroz;

    private Donante donante1;
    private Donacion donacionFideos;
    private Donacion donacionMixta;

    private Usuario usuarioAdmin;


    @BeforeEach
    void setUp() {
        usuarioAdmin = Usuario.builder()
                .username("admin@mail.com")
                .contrasena("123456")
                .permisos(new ArrayList<>())
                .build();
        usuarioAdmin.setId(1L);

        // Categorías
        categoriaAlimentos = Categoria.builder()
                .descripcion("Alimentos")
                .atributo(Atributo.VENCIMIENTO)
                .build();
        categoriaAlimentos.setId(1L);

        subCategoriaFideos = SubCategoria.builder()
                .descripcion("Fideos secos")
                .categoria(categoriaAlimentos)
                .unidadMinima(Unidad.KG)
                .build();
        subCategoriaFideos.setId(1L);

        subCategoriaArroz = SubCategoria.builder()
                .descripcion("Arroz")
                .categoria(categoriaAlimentos)
                .unidadMinima(Unidad.KG)
                .build();
        subCategoriaArroz.setId(2L);

        // Beneficiarios
        beneficiario1 = Beneficiario.builder()
                .tipoEntidad(TipoEntidad.COMEDOR)
                .razonSocial("Comedor Esperanza")
                .direccion(new Direccion("Av. Siempreviva 742", null, null))
                .cantActual(0L)
                .cantAnterior(0L)
                .build();
        beneficiario1.setId(1L);

        beneficiario2 = Beneficiario.builder()
                .tipoEntidad(TipoEntidad.ESCUELA)
                .razonSocial("Escuela Rural N°10")
                .direccion(new Direccion("Calle Falsa 123", null, null))
                .cantActual(5L)
                .cantAnterior(3L)
                .build();
        beneficiario2.setId(2L);

        // Necesidades
        necesidadFideos = Necesidad.builder()
                .beneficiario(beneficiario1)
                .descripcion("Fideos para el comedor semanal")
                .pedidos(new ArrayList<>(List.of(
                        new Pedido(subCategoriaFideos, 100.0, 0.0)
                )))
                .fechaInicio(LocalDate.now())
                .estado(EstadoNecesidad.enProceso)
                .build();
        necesidadFideos.setId(1L);

        necesidadArroz = Necesidad.builder()
                .beneficiario(beneficiario1)
                .descripcion("Arroz para el comedor semanal")
                .pedidos(new ArrayList<>(List.of(
                        new Pedido(subCategoriaArroz, 50.0, 0.0)
                )))
                .fechaInicio(LocalDate.now())
                .estado(EstadoNecesidad.enProceso)
                .build();
        necesidadArroz.setId(2L);

        necesidadFideosB2 = Necesidad.builder()
                .beneficiario(beneficiario2)
                .descripcion("Fideos para merienda escolar")
                .pedidos(new ArrayList<>(List.of(
                        new Pedido(subCategoriaFideos, 200.0, 0.0)
                )))
                .fechaInicio(LocalDate.now())
                .estado(EstadoNecesidad.enProceso)
                .build();
        necesidadFideosB2.setId(3L);

        // SubDonaciones
        Bien bienFideos = Bien.builder()
                .descripcion("Fideos secos")
                .cantidad(50.0)
                .vencimiento(LocalDate.of(2027, 1, 1))
                .build();

        subDonacionFideos = SubDonacion.builder()
                .subCategoria(subCategoriaFideos)
                .bienes(new ArrayList<>(List.of(bienFideos)))
                .historial(new ArrayList<>())
                .estado(EstadoDonacion.Deposito)
                .build();
        subDonacionFideos.setId(1L);

        Bien bienArroz = Bien.builder()
                .descripcion("Arroz largo fino")
                .cantidad(30.0)
                .vencimiento(LocalDate.of(2027, 6, 1))
                .build();

        subDonacionArroz = SubDonacion.builder()
                .subCategoria(subCategoriaArroz)
                .bienes(new ArrayList<>(List.of(bienArroz)))
                .historial(new ArrayList<>())
                .estado(EstadoDonacion.Deposito)
                .build();
        subDonacionArroz.setId(2L);

        donante1 = Donante.builder()
                .tipoDonante(TipoDonante.HUMANO)
                .nombre("Juan")
                .apellido("Pérez")
                .documento("12345678")
                .usuario(usuarioAdmin)
                .build();
        donante1.setId(1L);

// Donación simple: solo fideos
        donacionFideos = Donacion.builder()
                .donante(donante1)
                .fecha(LocalDate.now())
                .descripcion("Donación de fideos")
                .subDonaciones(new ArrayList<>(List.of(subDonacionFideos)))
                .build();
        donacionFideos.setId(1L);

        subDonacionFideos.setDonacion(donacionFideos);

        donacionMixta = Donacion.builder()
                .donante(donante1)
                .fecha(LocalDate.now())
                .descripcion("Donación mixta de alimentos")
                .subDonaciones(new ArrayList<>(List.of(subDonacionFideos, subDonacionArroz)))
                .build();
        donacionMixta.setId(2L);

        subDonacionFideos.setDonacion(donacionMixta);
        subDonacionArroz.setDonacion(donacionMixta);
    }

    Beneficiario beneficiario = new Beneficiario(
            TipoEntidad.COMEDOR,
            new Direccion("direccion", null, null),
            "comedor N°47",
            null,
            null,
            0L,
            0L,
            new ArrayList<>()
    );
    private final Donante donante = Donante.builder().build();
    private final LocalDate ahora = LocalDate.now();


    @Test
    void algoritmosCalculan() {
        AlgoritmoCompatibilidadSemantica algoritmoSemantica =
                new AlgoritmoCompatibilidadSemantica();
        AlgoritmoPrioridad algoritmoPrioridad =
                new AlgoritmoPrioridad();
        double resultadoSemantico = algoritmoSemantica.calcularPuntaje(subDonacionFideos, necesidadFideos);
        double resultadoPrioridad = algoritmoPrioridad.calcularPuntaje(subDonacionFideos, necesidadFideosB2);


        assertTrue(resultadoPrioridad >= 0 && resultadoPrioridad <= 1);
        assertTrue(resultadoSemantico >= 0 && resultadoSemantico <= 1);
    }

    @Test
    void algoritmoPrioridadFavoreceSubAtendidos() {
        AlgoritmoPrioridad algoritmo =
                new AlgoritmoPrioridad();

        List<Necesidad> necesidades = List.of(necesidadFideos, necesidadFideosB2);
        List<Puntaje> resultado = algoritmo.filtrarNecesidades(subDonacionFideos, necesidades);

        // beneficiario1.cantActual = 0
        // beneficiario2.cantActual = 5
        assertEquals(necesidadFideos, resultado.getFirst().getNecesidad());
    }

    @Test
    void algoritmosIgnoranNecesidadesDeOtraSubcategoria() {
        AlgoritmoCompatibilidadSemantica algoritmoSemantica =
                new AlgoritmoCompatibilidadSemantica();
        AlgoritmoPrioridad algoritmoPrioridad =
                new AlgoritmoPrioridad();

        List<Necesidad> necesidades = List.of(necesidadFideos, necesidadArroz);

        List<Puntaje> resultadoSemantico = algoritmoSemantica.filtrarNecesidades(subDonacionFideos, necesidades);
        List<Puntaje> resultadoPrioridad = algoritmoPrioridad.filtrarNecesidades(subDonacionFideos, necesidades);

        assertTrue(resultadoSemantico.stream().noneMatch(p -> p.getNecesidad().equals(necesidadArroz)));
        assertTrue(resultadoPrioridad.stream().noneMatch(p -> p.getNecesidad().equals(necesidadArroz)));
        assertTrue(resultadoSemantico.stream().anyMatch(p -> p.getNecesidad().equals(necesidadFideos)));
        assertTrue(resultadoPrioridad.stream().anyMatch(p -> p.getNecesidad().equals(necesidadFideos)));
    }

    @Test
    void algoritmoDevuelve10Matches() {
        AlgoritmoCompatibilidadSemantica algoritmo =
                new AlgoritmoCompatibilidadSemantica();

        // Crear 15 necesidades de fideos
        List<Necesidad> muchasNecesidades = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            Necesidad necesidad = Necesidad.builder()
                    .beneficiario(beneficiario1)
                    .descripcion("Necesidad " + i)
                    .pedidos(new ArrayList<>(List.of(
                            new Pedido(subCategoriaFideos, 100.0, 0.0)
                    )))
                    .estado(EstadoNecesidad.enProceso)
                    .build();
            necesidad.setId((long) i);
            muchasNecesidades.add(necesidad);
        }

        List<Puntaje> resultado = algoritmo.filtrarNecesidades(subDonacionFideos, muchasNecesidades);

        assertTrue(resultado.size() <= 10);
    }

    @Test
    void creacionRanking() {
        AlgoritmoCompatibilidadSemantica algoritmo = new AlgoritmoCompatibilidadSemantica();
        AlgoritmoPrioridad algoritmoPrioridad = new AlgoritmoPrioridad();

        List<Necesidad> muchasNecesidades = new ArrayList<>();
        for (int i = 0; i < 15; i++) {
            Necesidad necesidad = Necesidad.builder()
                    .beneficiario(beneficiario1)
                    .descripcion("Necesidad " + i)
                    .pedidos(new ArrayList<>(List.of(
                            new Pedido(subCategoriaFideos, 100.0, 0.0)
                    )))
                    .estado(EstadoNecesidad.enProceso)
                    .build();
            necesidad.setId((long) i);
            muchasNecesidades.add(necesidad);
        }

        List<Puntaje> resultadoSemantico = algoritmo.filtrarNecesidades(subDonacionFideos, muchasNecesidades);
        List<Puntaje> resultadoPrioridad = algoritmoPrioridad.filtrarNecesidades(subDonacionFideos, muchasNecesidades);

        Coincidencia coincidenciaSemantico = new Coincidencia(
                subDonacionFideos,
                null,
                resultadoSemantico,
                TipoAlgoritmo.COMPATIBILIDAD_SEMANTICA
        );

        Coincidencia coincidenciaPrioridad = new Coincidencia(
                subDonacionFideos,
                null,
                resultadoPrioridad,
                TipoAlgoritmo.PRIORIDAD_SUBATENDIDOS
        );

        Ranking ranking = new Ranking(
                subDonacionFideos,
                new ArrayList<>(List.of(coincidenciaPrioridad, coincidenciaSemantico))

        );

        List<Puntaje> coincidenciasTotales = ranking.getTop10();

        assertNotNull(coincidenciasTotales);
        assertFalse(coincidenciasTotales.isEmpty());

        List<Necesidad> necesidadesSemantico = coincidenciaSemantico.getPuntajes()
                .stream().map(Puntaje::getNecesidad).toList();
        List<Necesidad> necesidadesPrioridad = coincidenciaPrioridad.getPuntajes()
                .stream().map(Puntaje::getNecesidad).toList();

        assertTrue(coincidenciasTotales.stream()
                .allMatch(c -> necesidadesSemantico.contains(c.getNecesidad())
                        && necesidadesPrioridad.contains(c.getNecesidad())));


    }
}
