package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import ar.edu.utn.frba.ddsi.logistica.dto.filtro.EntregaFiltro;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.EntregaRepository;
import dev.morphia.Datastore;
import dev.morphia.query.filters.Filters;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Repository
public class MongoEntregaRepository implements EntregaRepository {
  private final Datastore datastore;
  private final IdGenerator idGenerator;

  @Override
  public Entrega save(Entrega entrega) {
    if (entrega.getId() == null)
      entrega.setId(idGenerator.nextId("entregasSeq"));
    datastore.save(entrega);
    return entrega;
  }

  @Override
  public Optional<Entrega> findById(Long id) {
    return Optional.ofNullable(
        datastore.find(Entrega.class).filter(Filters.eq("_id", id)).first());
  }

  @Override
  public Optional<Entrega> findByIdAndActivoTrue(Long id) {
    return Optional.ofNullable(
        datastore.find(Entrega.class).filter(Filters.eq("_id", id), Filters.eq("activo", true)).first());
  }

  public Page<Entrega> findAllByActivoTrue(
          EntregaFiltro filtro,
          Pageable pageable
  ) {
    var query = datastore.find(Entrega.class)
            .filter(Filters.eq("activo", true));

    if (filtro != null) {
      if (filtro.estado() != null)
        query.filter(Filters.eq("estado", filtro.estado()));

      if (filtro.beneficiarioId() != null)
        query.filter(Filters.eq("beneficiarioId", filtro.beneficiarioId()));

      if (filtro.donanteId() != null)
        query.filter(Filters.eq("donanteId", filtro.donanteId()));

      if (filtro.ids() != null && !filtro.ids().isEmpty())
        query.filter(Filters.in("id", filtro.ids()));
    }

    long total = query.count();

    var datos = query.stream()
            .skip(pageable.getOffset())
            .limit(pageable.getPageSize())
            .toList();
    return new PageImpl<>(datos, pageable, total);
  }

  @Override
  public void delete(Entrega entrega) {
    datastore.find(Entrega.class).filter(Filters.eq("_id", entrega.getId())).delete();
  }

  @Override
  public Optional<Entrega> findByDeliveryCodeAndActivoTrue(String deliveryCode) {
    return Optional.ofNullable(
        datastore.find(Entrega.class).filter(Filters.eq("deliveryCode", deliveryCode), Filters.eq("activo", true)).first());
  }

  @Override
  public Page<Entrega> findAllByActivoTrueAndEstado(Pageable pageable, EstadoEntrega estado) {
    var q = datastore.find(Entrega.class).filter(Filters.eq("activo", true), Filters.eq("estado", estado));
    long total = q.count();
    var datos = q.stream()
        .skip(pageable.getOffset())
        .limit(pageable.getPageSize())
        .toList();
    return new PageImpl<>(datos, pageable, total);
  }

  @Override
  public List<Entrega> findAllInRuta(List<String> ids) {
    return datastore.find(Entrega.class)
        .filter(Filters.in("deliveryCode", ids), Filters.eq("activo", true))
        .stream()
        .toList();
  }
}