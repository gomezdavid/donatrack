package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import ar.edu.utn.frba.ddsi.logistica.dto.graphql.CamionNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.ParadaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaNodo;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.ConsultasGraphQLRepository;
import com.mongodb.DBRef;
import com.mongodb.client.model.Projections;
import dev.morphia.Datastore;
import dev.morphia.query.FindOptions;
import dev.morphia.query.Query;
import dev.morphia.query.Sort;
import dev.morphia.query.filters.Filter;
import dev.morphia.query.filters.Filters;
import lombok.RequiredArgsConstructor;
import org.bson.Document;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

// los filtros se arman con morphia (asi los enums y las fechas se guardan y se comparan igual que
// en el resto del servicio). Las consultas principales excluyen los campos @Reference: si no,
// morphia trae el camion de cada entrega y cada entrega de cada destino de a una (N+1). Esas
// referencias se leen despues como ids crudos y se buscan con un solo $in
@RequiredArgsConstructor
@Repository
public class MongoConsultasGraphQLRepository implements ConsultasGraphQLRepository {
    private final Datastore datastore;

    /* ── entregas ──────────────────────────────────────────── */

    @Override
    public List<EntregaNodo> buscarEntregas(EntregaGraphQLFilter filtro, int pagina, int tamano) {
        return queryEntregas(filtro)
                .iterator(paginado(pagina, tamano).projection().exclude("camionResponsable"))
                .toList()
                .stream()
                .map(EntregaNodo::de)
                .toList();
    }

    @Override
    public long contarEntregas(EntregaGraphQLFilter filtro) {
        return queryEntregas(filtro).count();
    }

    @Override
    public List<EntregaNodo> entregasPorId(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return datastore.find(Entrega.class)
                .filter(Filters.in("_id", ids))
                .iterator(new FindOptions().projection().exclude("camionResponsable"))
                .toList()
                .stream()
                .map(EntregaNodo::de)
                .toList();
    }

    Query<Entrega> queryEntregas(EntregaGraphQLFilter f) {
        Query<Entrega> query = datastore.find(Entrega.class)
                .filter(Filters.eq("activo", true));
        if (f == null) return query;

        if (f.ids() != null) query.filter(Filters.in("_id", f.ids()));
        estados(query, f.estado(), f.estados());
        if (f.donanteId() != null) query.filter(Filters.eq("donanteId", f.donanteId()));
        if (f.beneficiarioId() != null) query.filter(Filters.eq("beneficiarioId", f.beneficiarioId()));
        if (f.camionId() != null) query.filter(Filters.eq("camionResponsable", referenciaCamion(f.camionId())));
        rangoDeFechas(query, "fechaAlta", f.fechaDesde(), f.fechaHasta());
        if (f.texto() != null && !f.texto().isBlank()) {
            // quote: el texto se busca literal, sin que un punto o un parentesis cambien la regex
            String patron = Pattern.quote(f.texto().trim());
            query.filter(Filters.or(
                    Filters.regex("direccion", patron).caseInsensitive(),
                    Filters.regex("deliveryCode", patron).caseInsensitive()));
        }
        return query;
    }

    /* ── rutas ─────────────────────────────────────────────── */

    @Override
    public List<RutaNodo> buscarRutas(RutaGraphQLFilter filtro, int pagina, int tamano) {
        return queryRutas(filtro)
                .iterator(paginado(pagina, tamano).projection().exclude("camion", "destinos"))
                .toList()
                .stream()
                .map(RutaNodo::de)
                .toList();
    }

    @Override
    public long contarRutas(RutaGraphQLFilter filtro) {
        return queryRutas(filtro).count();
    }

    Query<Ruta> queryRutas(RutaGraphQLFilter f) {
        Query<Ruta> query = datastore.find(Ruta.class)
                .filter(Filters.eq("activo", true));
        if (f == null) return query;

        if (f.ids() != null) query.filter(Filters.in("_id", f.ids()));
        estados(query, f.estado(), f.estados());
        if (f.camionId() != null) query.filter(Filters.eq("camion", referenciaCamion(f.camionId())));
        if (f.entregaId() != null) query.filter(Filters.eq("destinos.entrega", referenciaEntrega(f.entregaId())));
        if (f.beneficiarioId() != null)
            query.filter(Filters.in("destinos.entrega", entregasDelBeneficiario(f.beneficiarioId())));
        rangoDeFechas(query, "horarioEstimadoInicio", f.fechaDesde(), f.fechaHasta());
        return query;
    }

    // solo los ids: alcanzan para comparar contra la referencia de cada destino
    private List<Entrega> entregasDelBeneficiario(Long beneficiarioId) {
        return datastore.find(Entrega.class)
                .filter(Filters.eq("beneficiarioId", beneficiarioId))
                .iterator(new FindOptions().projection().include("_id"))
                .toList();
    }

    // para filtrar por una @Reference morphia necesita la entidad (la codifica igual que al guardarla);
    // con el id alcanza, no hace falta ir a buscarla
    private static Camion referenciaCamion(Long id) {
        Camion camion = new Camion();
        camion.setId(id);
        return camion;
    }

    private static Entrega referenciaEntrega(Long id) {
        Entrega entrega = new Entrega();
        entrega.setId(id);
        return entrega;
    }

    /* ── referencias (en lote) ─────────────────────────────── */

    @Override
    public Map<Long, Long> camionesDeEntregas(Collection<Long> entregaIds) {
        return idsReferenciados("entregas", "camionResponsable", entregaIds);
    }

    @Override
    public Map<Long, Long> camionesDeRutas(Collection<Long> rutaIds) {
        return idsReferenciados("rutas", "camion", rutaIds);
    }

    @Override
    public Map<Long, List<ParadaNodo>> paradasDeRutas(Collection<Long> rutaIds) {
        Map<Long, List<ParadaNodo>> paradas = new HashMap<>();
        if (rutaIds.isEmpty()) return paradas;

        ZoneId zona = datastore.getMapper().getConfig().dateStorage().getZone();
        for (Document ruta : crudos("rutas", "destinos", rutaIds)) {
            Long rutaId = comoLong(ruta.get("_id"));
            List<ParadaNodo> deLaRuta = new ArrayList<>();
            for (Document destino : ruta.getList("destinos", Document.class, List.of()))
                deLaRuta.add(new ParadaNodo(
                        rutaId,
                        destino.getInteger("orden"),
                        comoFechaHora(destino.get("horarioEstimadoLlegada"), zona),
                        idDeReferencia(destino.get("entrega"))));
            deLaRuta.sort(Comparator.comparing(ParadaNodo::orden, Comparator.nullsLast(Comparator.naturalOrder())));
            paradas.put(rutaId, deLaRuta);
        }
        return paradas;
    }

    @Override
    public List<CamionNodo> camionesPorId(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return datastore.find(Camion.class)
                .filter(Filters.in("_id", ids))
                .iterator()
                .toList()
                .stream()
                .map(CamionNodo::de)
                .toList();
    }

    /* ── utils ─────────────────────────────────────────────── */

    private static FindOptions paginado(int pagina, int tamano) {
        return new FindOptions()
                .sort(Sort.descending("_id"))
                .skip(pagina * tamano)
                .limit(tamano);
    }

    // dos condiciones sobre el mismo campo van juntas en un $and: sueltas, la segunda pisaria a la primera
    private static void todas(Query<?> query, List<Filter> condiciones) {
        if (condiciones.size() == 1) query.filter(condiciones.getFirst());
        else if (condiciones.size() > 1) query.filter(Filters.and(condiciones.toArray(Filter[]::new)));
    }

    private static void estados(Query<?> query, Object estado, Collection<?> estados) {
        List<Filter> condiciones = new ArrayList<>();
        if (estado != null) condiciones.add(Filters.eq("estado", estado));
        if (estados != null && !estados.isEmpty()) condiciones.add(Filters.in("estado", estados));
        todas(query, condiciones);
    }

    // morphia codifica el LocalDateTime con la misma zona con la que lo guarda, asi el rango compara bien
    private static void rangoDeFechas(Query<?> query, String campo, LocalDate desde, LocalDate hasta) {
        List<Filter> condiciones = new ArrayList<>();
        if (desde != null) condiciones.add(Filters.gte(campo, desde.atStartOfDay()));
        if (hasta != null) condiciones.add(Filters.lte(campo, LocalDateTime.of(hasta, LocalTime.MAX)));
        todas(query, condiciones);
    }

    // documentos crudos con un solo campo: morphia resolveria la referencia, aca solo queremos su id
    private Iterable<Document> crudos(String coleccion, String campo, Collection<Long> ids) {
        return datastore.getDatabase().getCollection(coleccion)
                .find(com.mongodb.client.model.Filters.in("_id", ids))
                .projection(Projections.include(campo));
    }

    private Map<Long, Long> idsReferenciados(String coleccion, String campo, Collection<Long> ids) {
        Map<Long, Long> referencias = new HashMap<>();
        if (ids.isEmpty()) return referencias;
        for (Document documento : crudos(coleccion, campo, ids)) {
            Long referenciado = idDeReferencia(documento.get(campo));
            if (referenciado != null) referencias.put(comoLong(documento.get("_id")), referenciado);
        }
        return referencias;
    }

    // morphia guarda @Reference como DBRef ({$ref, $id}); segun el codec llega como DBRef o como Document
    static Long idDeReferencia(Object referencia) {
        if (referencia instanceof DBRef dbRef) return comoLong(dbRef.getId());
        if (referencia instanceof Document documento) return comoLong(documento.get("$id"));
        return comoLong(referencia);
    }

    private static Long comoLong(Object valor) {
        return valor instanceof Number numero ? numero.longValue() : null;
    }

    // mismo criterio que el codec de morphia (DateStorage, UTC por defecto)
    private static LocalDateTime comoFechaHora(Object valor, ZoneId zona) {
        return valor instanceof Date fecha ? LocalDateTime.ofInstant(fecha.toInstant(), zona) : null;
    }
}
