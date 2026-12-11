package ar.edu.utn.frba.ddsi.donaciones.controllers.graphql;

import ar.edu.utn.frba.ddsi.commons.auth.ReglasAcceso;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.BeneficiarioNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.NecesidadGraphQLFilter;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.NecesidadNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.PaginaGraphQL;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.PedidoNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubCategoriaNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubDonacionNodo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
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

import java.util.List;
import java.util.Map;
import java.util.Set;

// necesidades con sus pedidos. Igual que en DonacionGraphQLController: la query trae las
// necesidades y beneficiario, pedidos, subcategoria y subdonaciones se cargan en lote si se piden
@Controller
@RequiredArgsConstructor
public class NecesidadGraphQLController {

    private final ConsultasGraphQLRepository consultas;

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public PaginaGraphQL<NecesidadNodo> necesidades(
            @Argument NecesidadGraphQLFilter filtro,
            @Argument Integer pagina,
            @Argument Integer tamano,
            DataFetchingFieldSelectionSet seleccion,
            GraphQLContext contexto
    ) {
        AlcanceConsulta alcance = AlcanceConsulta.de(contexto);
        Paginado paginado = Paginado.de(pagina, tamano);
        NecesidadGraphQLFilter acotado = alcance.acotar(filtro != null ? filtro : NecesidadGraphQLFilter.vacio());

        Specification<Necesidad> spec = ConsultaGraphQLSpecifications.necesidades(acotado);
        return paginado.armar(
                consultas.necesidades(spec, paginado.pagina(), paginado.tamano()),
                seleccion,
                () -> consultas.contarNecesidades(spec));
    }

    @PreAuthorize(ReglasAcceso.AUTENTICADO)
    @QueryMapping
    public NecesidadNodo necesidad(@Argument Long id, GraphQLContext contexto) {
        NecesidadGraphQLFilter acotado = AlcanceConsulta.de(contexto).acotar(NecesidadGraphQLFilter.porId(id));
        return consultas.necesidades(ConsultaGraphQLSpecifications.necesidades(acotado), 0, 1)
                .stream().findFirst().orElse(null);
    }

    /* ── campos de Necesidad (en lote) ─────────────────────── */

    @BatchMapping(typeName = "Necesidad")
    public Map<NecesidadNodo, BeneficiarioNodo> beneficiario(List<NecesidadNodo> necesidades) {
        Set<Long> ids = Lotes.ids(necesidades, NecesidadNodo::beneficiarioId);
        return Lotes.uno(necesidades, NecesidadNodo::beneficiarioId,
                Lotes.porId(consultas.beneficiarios(ids), BeneficiarioNodo::id));
    }

    @BatchMapping(typeName = "Necesidad")
    public Map<NecesidadNodo, List<PedidoNodo>> pedidos(List<NecesidadNodo> necesidades) {
        Set<Long> ids = Lotes.ids(necesidades, NecesidadNodo::id);
        return Lotes.muchos(necesidades, NecesidadNodo::id,
                consultas.pedidosDeNecesidades(ids), PedidoNodo::necesidadId);
    }

    /* ── campos de Pedido (en lote) ────────────────────────── */

    @BatchMapping(typeName = "Pedido", field = "subCategoria")
    public Map<PedidoNodo, SubCategoriaNodo> subCategoriaDePedido(List<PedidoNodo> pedidos) {
        Set<Long> ids = Lotes.ids(pedidos, PedidoNodo::subCategoriaId);
        return Lotes.uno(pedidos, PedidoNodo::subCategoriaId,
                Lotes.porId(consultas.subCategorias(ids), SubCategoriaNodo::id));
    }

    // un donante que mira una necesidad solo ve, dentro de cada pedido, lo que dono el
    @BatchMapping(typeName = "Pedido", field = "subDonaciones")
    public Map<PedidoNodo, List<SubDonacionNodo>> subDonacionesDePedido(List<PedidoNodo> pedidos, GraphQLContext contexto) {
        Set<Long> ids = Lotes.ids(pedidos, PedidoNodo::id);
        Specification<SubDonacion> spec = ConsultaGraphQLSpecifications.dePedidos(ids)
                .and(ConsultaGraphQLSpecifications.activas())
                .and(AlcanceConsulta.de(contexto).subDonacionesVisibles());
        return Lotes.muchos(pedidos, PedidoNodo::id, consultas.subDonaciones(spec), SubDonacionNodo::pedidoId);
    }
}
