package ar.edu.utn.frba.ddsi.donaciones.controllers.graphql;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.BienNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.DonacionGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.DonacionNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.DonanteNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.EstadoSubDonacionNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.NecesidadNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.PaginaGraphQL;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubCategoriaNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubDonacionGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubDonacionNodo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.graphql.ConsultasGraphQLRepository;
import ar.edu.utn.frba.ddsi.donaciones.models.repositories.specifications.ConsultaGraphQLSpecifications;
import graphql.GraphQLContext;
import graphql.schema.DataFetchingFieldSelectionSet;
import lombok.RequiredArgsConstructor;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// consultas de donaciones y subdonaciones. Las queries traen solo la fila (un select paginado);
// cada campo anidado tiene su @BatchMapping, que corre una vez por request para todas las filas
// y solo si el campo esta en la consulta: pedir menos campos es hacer menos selects
@Controller
@RequiredArgsConstructor
public class DonacionGraphQLController {

    private final ConsultasGraphQLRepository consultas;

    /* ── queries ───────────────────────────────────────────── */

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public PaginaGraphQL<SubDonacionNodo> subdonaciones(
            @Argument SubDonacionGraphQLFilter filtro,
            @Argument Integer pagina,
            @Argument Integer tamano,
            DataFetchingFieldSelectionSet seleccion,
            GraphQLContext contexto
    ) {
        AlcanceConsulta alcance = AlcanceConsulta.de(contexto);
        Paginado paginado = Paginado.de(pagina, tamano);
        SubDonacionGraphQLFilter acotado = alcance.acotar(filtro != null ? filtro : SubDonacionGraphQLFilter.vacio());

        Specification<SubDonacion> spec = ConsultaGraphQLSpecifications.subDonaciones(acotado);
        return paginado.armar(
                consultas.subDonaciones(spec, paginado.pagina(), paginado.tamano()),
                seleccion,
                () -> consultas.contarSubDonaciones(spec));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public SubDonacionNodo subdonacion(@Argument Long id, GraphQLContext contexto) {
        SubDonacionGraphQLFilter acotado = AlcanceConsulta.de(contexto).acotar(SubDonacionGraphQLFilter.porId(id));
        return consultas.subDonaciones(ConsultaGraphQLSpecifications.subDonaciones(acotado), 0, 1)
                .stream().findFirst().orElse(null);
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public PaginaGraphQL<DonacionNodo> donaciones(
            @Argument DonacionGraphQLFilter filtro,
            @Argument Integer pagina,
            @Argument Integer tamano,
            DataFetchingFieldSelectionSet seleccion,
            GraphQLContext contexto
    ) {
        AlcanceConsulta alcance = AlcanceConsulta.de(contexto);
        Paginado paginado = Paginado.de(pagina, tamano);
        DonacionGraphQLFilter acotado = alcance.acotar(filtro != null ? filtro : DonacionGraphQLFilter.vacio());

        Specification<Donacion> spec = ConsultaGraphQLSpecifications.donaciones(acotado);
        return paginado.armar(
                consultas.donaciones(spec, paginado.pagina(), paginado.tamano()),
                seleccion,
                () -> consultas.contarDonaciones(spec));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public DonacionNodo donacion(@Argument Long id, GraphQLContext contexto) {
        DonacionGraphQLFilter acotado = AlcanceConsulta.de(contexto).acotar(DonacionGraphQLFilter.porId(id));
        return consultas.donaciones(ConsultaGraphQLSpecifications.donaciones(acotado), 0, 1)
                .stream().findFirst().orElse(null);
    }

    /* ── campos de SubDonacion (en lote) ───────────────────── */

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, SubCategoriaNodo> subCategoria(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::subCategoriaId);
        return Lotes.uno(subdonaciones, SubDonacionNodo::subCategoriaId,
                Lotes.porId(consultas.subCategorias(ids), SubCategoriaNodo::id));
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, DonanteNodo> donante(List<SubDonacionNodo> subdonaciones) {
        return Lotes.uno(subdonaciones, SubDonacionNodo::donanteId, donantesPorId(subdonaciones));
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, String> donanteNombre(List<SubDonacionNodo> subdonaciones) {
        Map<Long, DonanteNodo> donantes = donantesPorId(subdonaciones);
        Map<SubDonacionNodo, String> nombres = new LinkedHashMap<>();
        for (SubDonacionNodo sub : subdonaciones) {
            DonanteNodo donante = donantes.get(sub.donanteId());
            if (donante != null && donante.nombre() != null) nombres.put(sub, donante.nombre());
        }
        return nombres;
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, String> beneficiarioNombre(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::beneficiarioId);
        Map<Long, String> nombres = new HashMap<>();
        consultas.beneficiarios(ids).forEach(b -> {
            if (b.razonSocial() != null && !b.razonSocial().isBlank()) nombres.put(b.id(), b.razonSocial());
        });
        return Lotes.uno(subdonaciones, SubDonacionNodo::beneficiarioId, nombres);
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, LocalDate> vencimiento(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::id);
        return Lotes.uno(subdonaciones, SubDonacionNodo::id, consultas.vencimientos(ids));
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, DonacionNodo> donacion(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::donacionId);
        List<DonacionNodo> donaciones = consultas.donaciones(ConsultaGraphQLSpecifications.idsDonacion(ids));
        return Lotes.uno(subdonaciones, SubDonacionNodo::donacionId, Lotes.porId(donaciones, DonacionNodo::id));
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, NecesidadNodo> necesidad(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::necesidadId);
        if (ids.isEmpty()) return Map.of();
        List<NecesidadNodo> necesidades = consultas.necesidades(ConsultaGraphQLSpecifications.idsNecesidad(ids));
        return Lotes.uno(subdonaciones, SubDonacionNodo::necesidadId, Lotes.porId(necesidades, NecesidadNodo::id));
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, List<BienNodo>> bienes(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::id);
        return Lotes.muchos(subdonaciones, SubDonacionNodo::id,
                consultas.bienesDeSubDonaciones(ids), BienNodo::subDonacionId);
    }

    @BatchMapping(typeName = "SubDonacion")
    public Map<SubDonacionNodo, List<EstadoSubDonacionNodo>> estados(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::id);
        return Lotes.muchos(subdonaciones, SubDonacionNodo::id,
                consultas.historialDeSubDonaciones(ids), EstadoSubDonacionNodo::subDonacionId);
    }

    /* ── campos de Donacion (en lote) ──────────────────────── */

    @BatchMapping(typeName = "Donacion", field = "donante")
    public Map<DonacionNodo, DonanteNodo> donanteDeDonacion(List<DonacionNodo> donaciones) {
        Set<Long> ids = Lotes.ids(donaciones, DonacionNodo::donanteId);
        return Lotes.uno(donaciones, DonacionNodo::donanteId, Lotes.porId(consultas.donantes(ids), DonanteNodo::id));
    }

    @BatchMapping(typeName = "Donacion", field = "representante")
    public Map<DonacionNodo, DonanteNodo> representanteDeDonacion(List<DonacionNodo> donaciones) {
        Set<Long> ids = Lotes.ids(donaciones, DonacionNodo::representanteId);
        return Lotes.uno(donaciones, DonacionNodo::representanteId, Lotes.porId(consultas.donantes(ids), DonanteNodo::id));
    }

    // las subdonaciones de una donacion se filtran con el alcance: una entidad que llega a la
    // donacion desde lo que recibio no ve lo que se le asigno a otras
    @BatchMapping(typeName = "Donacion", field = "subDonaciones")
    public Map<DonacionNodo, List<SubDonacionNodo>> subDonacionesDeDonacion(List<DonacionNodo> donaciones, GraphQLContext contexto) {
        Set<Long> ids = Lotes.ids(donaciones, DonacionNodo::id);
        Specification<SubDonacion> spec = ConsultaGraphQLSpecifications.deDonaciones(ids)
                .and(ConsultaGraphQLSpecifications.activas())
                .and(AlcanceConsulta.de(contexto).subDonacionesVisibles());
        return Lotes.muchos(donaciones, DonacionNodo::id, consultas.subDonaciones(spec), SubDonacionNodo::donacionId);
    }

    /* ── utils ─────────────────────────────────────────────── */

    private Map<Long, DonanteNodo> donantesPorId(List<SubDonacionNodo> subdonaciones) {
        Set<Long> ids = Lotes.ids(subdonaciones, SubDonacionNodo::donanteId);
        return Lotes.porId(consultas.donantes(ids), DonanteNodo::id);
    }
}
