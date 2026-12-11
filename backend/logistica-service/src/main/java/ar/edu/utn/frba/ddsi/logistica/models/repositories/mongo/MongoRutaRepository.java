package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;
import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.Ruta;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.RutaRepository;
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
public class MongoRutaRepository implements RutaRepository {
  private final Datastore datastore;
  private final IdGenerator idGenerator;

  @Override
  public Ruta save(Ruta ruta) {
    if (ruta.getId() == null) ruta.setId(idGenerator.nextId("rutasSeq"));
    datastore.save(ruta);
    return ruta;
  }

  @Override
  public Optional<Ruta> findByIdAndActivoTrue(Long id) {
    return Optional.ofNullable(
        datastore.find(Ruta.class).filter(Filters.eq("_id", id), Filters.eq("activo", true)).first());
  }

  @Override
  public Page<Ruta> findAllByActivoTrue(Pageable pageable) {
    long total = datastore.find(Ruta.class).filter(Filters.eq("activo", true)).count();
    var datos = datastore.find(Ruta.class).filter(Filters.eq("activo", true)).stream()
        .skip(pageable.getOffset())
        .limit(pageable.getPageSize())
        .toList();
    return new PageImpl<>(datos, pageable, total);
  }

  @Override
  public void delete(Ruta ruta) {
    datastore.find(Ruta.class).filter(Filters.eq("_id", ruta.getId())).delete();
  }

  @Override
  public List<Ruta> findNoCompletadasByCamion(Camion camion) {
    return datastore.find(Ruta.class)
        .filter(
            Filters.eq("camion", camion),
            Filters.eq("activo", true),
            Filters.ne("estado", EstadoRuta.COMPLETADA))
        .stream()
        .toList();
  }
}