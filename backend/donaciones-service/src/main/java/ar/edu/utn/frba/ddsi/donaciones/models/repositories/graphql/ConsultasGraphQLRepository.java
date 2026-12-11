package ar.edu.utn.frba.ddsi.donaciones.models.repositories.graphql;

import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.BeneficiarioNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.BienNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.DonacionNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.DonanteNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.EstadoSubDonacionNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.NecesidadNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.PedidoNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubCategoriaNodo;
import ar.edu.utn.frba.ddsi.donaciones.dto.graphql.SubDonacionNodo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.beneficiario.Beneficiario;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Donacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CompoundSelection;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

// lecturas para graphql (los lotes con una lista de ids vacia no van a la base). Todas devuelven records (select new / construct) en vez de entidades:
// asi no se disparan los @ManyToOne EAGER (que en un listado son un select por fila) y no hay
// lazy loading fuera de la transaccion cuando graphql resuelve los campos en otro hilo
@Repository
@Transactional(readOnly = true)
public class ConsultasGraphQLRepository {

    @PersistenceContext
    private EntityManager em;

    /* ── subdonaciones ─────────────────────────────────────── */

    public List<SubDonacionNodo> subDonaciones(Specification<SubDonacion> spec, int pagina, int tamano) {
        return buscar(SubDonacion.class, SubDonacionNodo.class, spec, this::seleccionSubDonacion)
                .setFirstResult(pagina * tamano)
                .setMaxResults(tamano)
                .getResultList();
    }

    // sin paginar: lo usan los lotes (subdonaciones de varias donaciones o pedidos a la vez)
    public List<SubDonacionNodo> subDonaciones(Specification<SubDonacion> spec) {
        return buscar(SubDonacion.class, SubDonacionNodo.class, spec, this::seleccionSubDonacion).getResultList();
    }

    public long contarSubDonaciones(Specification<SubDonacion> spec) {
        return contar(SubDonacion.class, spec);
    }

    private CompoundSelection<SubDonacionNodo> seleccionSubDonacion(Root<SubDonacion> root, CriteriaBuilder cb) {
        // left join explicitos: una subdonacion sin pedido (todavia en deposito) tiene que salir igual
        Join<SubDonacion, Donacion> donacion = root.join("donacion", JoinType.LEFT);
        Join<Donacion, Donante> donante = donacion.join("donante", JoinType.LEFT);
        Join<SubDonacion, Pedido> pedido = root.join("pedido", JoinType.LEFT);
        Join<Pedido, Necesidad> necesidad = pedido.join("necesidad", JoinType.LEFT);
        Join<Necesidad, Beneficiario> beneficiario = necesidad.join("beneficiario", JoinType.LEFT);
        return cb.construct(SubDonacionNodo.class,
                root.get("id"),
                root.get("estado"),
                root.get("fechaAlta"),
                root.get("cantidad"),
                root.get("pesoKg"),
                root.get("volumenM3"),
                donacion.get("id"),
                root.join("subCategoria", JoinType.LEFT).get("id"),
                pedido.get("id"),
                necesidad.get("id"),
                donante.get("id"),
                beneficiario.get("id"));
    }

    /* ── donaciones ────────────────────────────────────────── */

    public List<DonacionNodo> donaciones(Specification<Donacion> spec, int pagina, int tamano) {
        return buscar(Donacion.class, DonacionNodo.class, spec, this::seleccionDonacion)
                .setFirstResult(pagina * tamano)
                .setMaxResults(tamano)
                .getResultList();
    }

    public List<DonacionNodo> donaciones(Specification<Donacion> spec) {
        return buscar(Donacion.class, DonacionNodo.class, spec, this::seleccionDonacion).getResultList();
    }

    public long contarDonaciones(Specification<Donacion> spec) {
        return contar(Donacion.class, spec);
    }

    private CompoundSelection<DonacionNodo> seleccionDonacion(Root<Donacion> root, CriteriaBuilder cb) {
        return cb.construct(DonacionNodo.class,
                root.get("id"),
                root.get("fecha"),
                root.get("descripcion"),
                root.join("donante", JoinType.LEFT).get("id"),
                root.join("representante", JoinType.LEFT).get("id"),
                root.get("fechaAlta"));
    }

    /* ── necesidades ───────────────────────────────────────── */

    public List<NecesidadNodo> necesidades(Specification<Necesidad> spec, int pagina, int tamano) {
        return buscar(Necesidad.class, NecesidadNodo.class, spec, this::seleccionNecesidad)
                .setFirstResult(pagina * tamano)
                .setMaxResults(tamano)
                .getResultList();
    }

    public List<NecesidadNodo> necesidades(Specification<Necesidad> spec) {
        return buscar(Necesidad.class, NecesidadNodo.class, spec, this::seleccionNecesidad).getResultList();
    }

    public long contarNecesidades(Specification<Necesidad> spec) {
        return contar(Necesidad.class, spec);
    }

    private CompoundSelection<NecesidadNodo> seleccionNecesidad(Root<Necesidad> root, CriteriaBuilder cb) {
        return cb.construct(NecesidadNodo.class,
                root.get("id"),
                root.get("descripcion"),
                root.get("estado"),
                root.get("fechaInicio"),
                root.get("fechaFinalizacion"),
                root.join("beneficiario", JoinType.LEFT).get("id"),
                root.get("fechaAlta"));
    }

    /* ── lotes por id (un select para todos los padres) ────── */

    public List<PedidoNodo> pedidosDeNecesidades(Collection<Long> necesidadIds) {
        if (necesidadIds.isEmpty()) return List.of();
        return em.createQuery("""
                        SELECT new %s(p.id, n.id, s.id, p.cantidadObjetivo, p.cantidadActual)
                        FROM Pedido p JOIN p.necesidad n LEFT JOIN p.subCategoria s
                        WHERE p.activo = true AND n.id IN :ids
                        ORDER BY p.id
                        """.formatted(PedidoNodo.class.getName()), PedidoNodo.class)
                .setParameter("ids", necesidadIds)
                .getResultList();
    }

    public List<SubCategoriaNodo> subCategorias(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return em.createQuery("""
                        SELECT new %s(s.id, s.descripcion, s.unidadMinima, c.id, c.descripcion)
                        FROM SubCategoria s LEFT JOIN s.categoria c
                        WHERE s.id IN :ids
                        """.formatted(SubCategoriaNodo.class.getName()), SubCategoriaNodo.class)
                .setParameter("ids", ids)
                .getResultList();
    }

    public List<DonanteNodo> donantes(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return em.createQuery("""
                        SELECT new %s(d.id, d.tipoDonante, d.nombre, d.apellido, d.razonSocial)
                        FROM Donante d
                        WHERE d.id IN :ids
                        """.formatted(DonanteNodo.class.getName()), DonanteNodo.class)
                .setParameter("ids", ids)
                .getResultList();
    }

    public List<BeneficiarioNodo> beneficiarios(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return em.createQuery("""
                        SELECT new %s(b.id, b.razonSocial, b.tipoEntidad, b.direccion.direccion)
                        FROM Beneficiario b
                        WHERE b.id IN :ids
                        """.formatted(BeneficiarioNodo.class.getName()), BeneficiarioNodo.class)
                .setParameter("ids", ids)
                .getResultList();
    }

    public List<BienNodo> bienesDeSubDonaciones(Collection<Long> subDonacionIds) {
        if (subDonacionIds.isEmpty()) return List.of();
        return em.createQuery("""
                        SELECT new %s(b.id, sd.id, b.descripcion, b.mediaId, b.cantidad, b.pesoKg,
                                      b.volumenM3, b.estado, b.vencimiento)
                        FROM Bien b JOIN b.subDonacion sd
                        WHERE b.activo = true AND sd.id IN :ids
                        ORDER BY b.id
                        """.formatted(BienNodo.class.getName()), BienNodo.class)
                .setParameter("ids", subDonacionIds)
                .getResultList();
    }

    public List<EstadoSubDonacionNodo> historialDeSubDonaciones(Collection<Long> subDonacionIds) {
        if (subDonacionIds.isEmpty()) return List.of();
        return em.createQuery("""
                        SELECT new %s(h.id, sd.id, h.responsable, h.estado, h.estadoAnterior,
                                      h.razon, h.mediaId, h.timeStamp)
                        FROM HistorialEstadoDonacion h JOIN h.subDonacion sd
                        WHERE h.activo = true AND sd.id IN :ids
                        ORDER BY h.id
                        """.formatted(EstadoSubDonacionNodo.class.getName()), EstadoSubDonacionNodo.class)
                .setParameter("ids", subDonacionIds)
                .getResultList();
    }

    // el vencimiento mas proximo entre los bienes de cada subdonacion (mismo criterio que la API REST)
    public Map<Long, LocalDate> vencimientos(Collection<Long> subDonacionIds) {
        if (subDonacionIds.isEmpty()) return Map.of();
        List<Object[]> filas = em.createQuery("""
                        SELECT b.subDonacion.id, MIN(b.vencimiento)
                        FROM Bien b
                        WHERE b.activo = true AND b.subDonacion.id IN :ids
                        GROUP BY b.subDonacion.id
                        """, Object[].class)
                .setParameter("ids", subDonacionIds)
                .getResultList();
        Map<Long, LocalDate> vencimientos = new HashMap<>();
        filas.forEach(fila -> vencimientos.put((Long) fila[0], (LocalDate) fila[1]));
        return vencimientos;
    }

    /* ── utils ─────────────────────────────────────────────── */

    private <E, R> TypedQuery<R> buscar(
            Class<E> entidad,
            Class<R> resultado,
            Specification<E> spec,
            BiFunction<Root<E>, CriteriaBuilder, CompoundSelection<R>> seleccion
    ) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<R> query = cb.createQuery(resultado);
        Root<E> root = query.from(entidad);
        query.select(seleccion.apply(root, cb));
        Predicate predicado = spec.toPredicate(root, query, cb);
        if (predicado != null)
            query.where(predicado);
        query.orderBy(cb.desc(root.get("id")));
        return em.createQuery(query);
    }

    private <E> long contar(Class<E> entidad, Specification<E> spec) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Long> query = cb.createQuery(Long.class);
        Root<E> root = query.from(entidad);
        query.select(cb.count(root));
        Predicate predicado = spec.toPredicate(root, query, cb);
        if (predicado != null)
            query.where(predicado);
        return em.createQuery(query).getSingleResult();
    }
}
