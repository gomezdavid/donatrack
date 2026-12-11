package ar.edu.utn.frba.ddsi.logistica.models.repositories.mongo;

import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.UbicacionCamion;
import ar.edu.utn.frba.ddsi.logistica.models.repositories.UbicacionRepository;
import dev.morphia.Datastore;
import dev.morphia.query.FindOptions;
import dev.morphia.query.Sort;

import dev.morphia.query.filters.Filters;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Repository
public class MongoUbicacionRepository implements UbicacionRepository {
	private final Datastore datastore;
	private final IdGenerator idGenerator;

	@Override
	public UbicacionCamion save(UbicacionCamion ubicacion) {
		if (ubicacion.getId() == null) ubicacion.setId(idGenerator.nextId("ubicacionesSeq"));
		datastore.save(ubicacion);
		return ubicacion;
	}

	// mismo orden que UbicacionCamion.MAS_RECIENTE_PRIMERO: timestamp y, si empatan, el ultimo id.
	// la usan tanto /{camionId} como el listado de ultimas posiciones (antes el listado traia toda
	// la coleccion a memoria y elegia por su cuenta, y podia no coincidir)
	@Override
	public Optional<UbicacionCamion> findUltimaUbicacion(Camion camion) {
		return Optional.ofNullable(
				datastore.find(UbicacionCamion.class,
								new FindOptions().sort(Sort.descending("timestamp"), Sort.descending("_id")))
						.filter(Filters.eq("camion", camion))
						.first());
	}

	@Override
	public List<UbicacionCamion> findAllByCamion(Camion camion) {
		return datastore.find(UbicacionCamion.class)
				.filter(Filters.eq("camion", camion))
				.stream()
				.toList();
	}
}
