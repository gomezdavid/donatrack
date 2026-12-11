package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.PlanificacionRuta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.PlanificacionRepository;
import dev.morphia.Datastore;
import dev.morphia.query.filters.Filters;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@RequiredArgsConstructor
@Repository
public class MongoPlanificacionRepository implements PlanificacionRepository {
  private final Datastore datastore;
  private final IdGenerator idGenerator;

  @Override
  public PlanificacionRuta save(PlanificacionRuta planificacion) {
    if (planificacion.getId() == null) planificacion.setId(idGenerator.nextId("planificacionesSeq"));
    datastore.save(planificacion);
    return planificacion;
  }

  @Override
  public Optional<PlanificacionRuta> findByIdAndActivoTrue(Long id) {
    return Optional.ofNullable(
        datastore.find(PlanificacionRuta.class).filter(Filters.eq("_id", id), Filters.eq("activo", true)).first());
  }

  @Override
  public Page<PlanificacionRuta> findAllByActivoTrue(Pageable pageable) {
    long total = datastore.find(PlanificacionRuta.class).filter(Filters.eq("activo", true)).count();
    var datos = datastore.find(PlanificacionRuta.class).filter(Filters.eq("activo", true)).stream()
        .skip(pageable.getOffset())
        .limit(pageable.getPageSize())
        .toList();
    return new PageImpl<>(datos, pageable, total);
  }

  @Override
  public void delete(PlanificacionRuta planificacion) {
    datastore.find(PlanificacionRuta.class).filter(Filters.eq("_id", planificacion.getId())).delete();
  }

  @Override
  public Optional<PlanificacionRuta> findByRequestIdAndActivoTrue(String requestId) {
    return Optional.ofNullable(
        datastore.find(PlanificacionRuta.class).filter(Filters.eq("requestId", requestId), Filters.eq("activo", true)).first());
  }
}