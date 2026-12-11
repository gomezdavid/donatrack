package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.CamionRepository;
import dev.morphia.query.filters.Filters;
import dev.morphia.Datastore;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Repository
public class MongoCamionRepository implements CamionRepository {
  private final Datastore datastore;
  private final IdGenerator idGenerator;

  public Camion save(Camion c) {
    if (c.getId() == null) c.setId(idGenerator.nextId("camionesSeq"));
    datastore.save(c);
    return c;
  }

  public Optional<Camion> findByIdAndActivoTrue(Long id) {
    return Optional.ofNullable(
        datastore.find(Camion.class).filter(Filters.eq("_id", id), Filters.eq("activo", true)).first());
  }

  public Optional<Camion> findByUsuarioIdAndActivoTrue(Long usuarioId) {
    return Optional.ofNullable(
        datastore.find(Camion.class).filter(Filters.eq("usuarioId", usuarioId), Filters.eq("activo", true)).first());
  }

  public Page<Camion> findAllByActivoTrue(Pageable pageable) {
    long total = datastore.find(Camion.class).filter(Filters.eq("activo", true)).count();
    var datos = datastore.find(Camion.class).filter(Filters.eq("activo", true)).stream()
        .skip(pageable.getOffset())
        .limit(pageable.getPageSize())
        .toList();
    return new PageImpl<>(datos, pageable, total);
  }

  public void delete(Long id) {
    datastore.find(Camion.class).filter(Filters.eq("_id", id)).delete();
  }

  public Optional<Camion> findByPatenteAndActivoTrue(String patente) {
    return Optional.ofNullable(
        datastore.find(Camion.class).filter(Filters.eq("patente", patente), Filters.eq("activo", true)).first());
  }

  public Page<Camion> findAllByActivoTrueAndEstado(Pageable pageable, EstadoCamion estado) {
    var q = datastore.find(Camion.class).filter(Filters.eq("activo", true), Filters.eq("estado", estado));
    long total = q.count();
    var datos = q.stream()
        .skip(pageable.getOffset())
        .limit(pageable.getPageSize())
        .toList();
    return new PageImpl<>(datos, pageable, total);
  }

  public List<Camion> findAllByIdInAndActivoTrue(List<Long> ids) {
    return datastore.find(Camion.class)
        .filter(Filters.in("_id", ids), Filters.eq("activo", true))
        .stream()
        .toList();
  }
}