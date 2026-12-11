package ar.edu.utn.frba.ddsi.logistica.controllers.graphql;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.CamionNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.PaginaGraphQL;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.ParadaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaNodo;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.ConsultasGraphQLRepository;
import graphql.GraphQLContext;
import graphql.schema.DataFetchingFieldSelectionSet;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// graphql de logistica: entregas y rutas con filtros, paginacion y seleccion de campos. La query
// trae solo los documentos (sin resolver referencias); camion, paradas y la entrega de cada
// parada se cargan con @BatchMapping, una consulta por campo para toda la pagina y solo si se piden
@Controller
@RequiredArgsConstructor
public class LogisticaGraphQLController {

    private final ConsultasGraphQLRepository consultas;
    private final CamionRepository camionRepository;

    /* ── queries ───────────────────────────────────────────── */

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public PaginaGraphQL<EntregaNodo> entregas(
            @Argument EntregaGraphQLFilter filtro,
            @Argument Integer pagina,
            @Argument Integer tamano,
            DataFetchingFieldSelectionSet seleccion,
            GraphQLContext contexto
    ) {
        Paginado paginado = Paginado.de(pagina, tamano);
        Optional<EntregaGraphQLFilter> acotado = alcance(contexto)
                .acotar(filtro != null ? filtro : EntregaGraphQLFilter.vacio());
        if (acotado.isEmpty()) return paginado.vacia();

        EntregaGraphQLFilter criterios = acotado.get();
        return paginado.armar(
                consultas.buscarEntregas(criterios, paginado.pagina(), paginado.tamano()),
                seleccion,
                () -> consultas.contarEntregas(criterios));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public EntregaNodo entrega(@Argument Long id, GraphQLContext contexto) {
        return alcance(contexto).acotar(EntregaGraphQLFilter.porId(id))
                .flatMap(criterios -> consultas.buscarEntregas(criterios, 0, 1).stream().findFirst())
                .orElse(null);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public PaginaGraphQL<RutaNodo> rutas(
            @Argument RutaGraphQLFilter filtro,
            @Argument Integer pagina,
            @Argument Integer tamano,
            DataFetchingFieldSelectionSet seleccion,
            GraphQLContext contexto
    ) {
        Paginado paginado = Paginado.de(pagina, tamano);
        Optional<RutaGraphQLFilter> acotado = alcance(contexto)
                .acotar(filtro != null ? filtro : RutaGraphQLFilter.vacio());
        if (acotado.isEmpty()) return paginado.vacia();

        RutaGraphQLFilter criterios = acotado.get();
        return paginado.armar(
                consultas.buscarRutas(criterios, paginado.pagina(), paginado.tamano()),
                seleccion,
                () -> consultas.contarRutas(criterios));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public RutaNodo ruta(@Argument Long id, GraphQLContext contexto) {
        return alcance(contexto).acotar(RutaGraphQLFilter.porId(id))
                .flatMap(criterios -> consultas.buscarRutas(criterios, 0, 1).stream().findFirst())
                .orElse(null);
    }

    /* ── campos anidados (en lote) ─────────────────────────── */

    @BatchMapping(typeName = "Entrega", field = "camion")
    public Map<EntregaNodo, CamionNodo> camionDeEntrega(List<EntregaNodo> entregas) {
        Map<Long, Long> camionPorEntrega = consultas.camionesDeEntregas(Lotes.ids(entregas, EntregaNodo::id));
        Map<Long, CamionNodo> camiones = camiones(camionPorEntrega.values());
        return Lotes.uno(entregas, e -> camionPorEntrega.get(e.id()), camiones);
    }

    @BatchMapping(typeName = "Ruta", field = "camion")
    public Map<RutaNodo, CamionNodo> camionDeRuta(List<RutaNodo> rutas) {
        Map<Long, Long> camionPorRuta = consultas.camionesDeRutas(Lotes.ids(rutas, RutaNodo::id));
        Map<Long, CamionNodo> camiones = camiones(camionPorRuta.values());
        return Lotes.uno(rutas, r -> camionPorRuta.get(r.id()), camiones);
    }

    @BatchMapping(typeName = "Ruta", field = "paradas")
    public Map<RutaNodo, List<ParadaNodo>> paradas(List<RutaNodo> rutas) {
        Map<Long, List<ParadaNodo>> paradasPorRuta = consultas.paradasDeRutas(Lotes.ids(rutas, RutaNodo::id));
        Map<RutaNodo, List<ParadaNodo>> resultado = new LinkedHashMap<>();
        rutas.forEach(ruta -> resultado.put(ruta, paradasPorRuta.getOrDefault(ruta.id(), List.of())));
        return resultado;
    }

    @BatchMapping(typeName = "Parada", field = "entrega")
    public Map<ParadaNodo, EntregaNodo> entregaDeParada(List<ParadaNodo> paradas) {
        Set<Long> ids = Lotes.ids(paradas, ParadaNodo::entregaId);
        return Lotes.uno(paradas, ParadaNodo::entregaId, Lotes.porId(consultas.entregasPorId(ids), EntregaNodo::id));
    }

    /* ── utils ─────────────────────────────────────────────── */

    private AlcanceLogistica alcance(GraphQLContext contexto) {
        return AlcanceLogistica.de(contexto, usuarioId ->
                camionRepository.findByUsuarioIdAndActivoTrue(usuarioId).map(Camion::getId));
    }

    private Map<Long, CamionNodo> camiones(Collection<Long> ids) {
        return Lotes.porId(consultas.camionesPorId(Set.copyOf(ids)), CamionNodo::id);
    }
}
