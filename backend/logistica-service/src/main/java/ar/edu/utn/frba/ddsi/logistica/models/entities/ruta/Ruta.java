package ar.edu.utn.frba.ddsi.logistica.models.entities.ruta;


import ar.edu.utn.frba.ddsi.logistica.models.PersistenteActivable;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.EstadoCamion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Reference;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Getter @Setter
@NoArgsConstructor
@SuperBuilder
@Entity("rutas")
public class Ruta extends PersistenteActivable {
    // data del DTO
    private String assignedRouteId;      // id que devuelve el componente externo
    private LocalDateTime horarioEstimadoInicio;
    private LocalDateTime horarioEstimadoFin;
    private Double distanciaTotalKm;
    private Integer duracionTotalMins;


    @Reference
    private Camion camion;
    private EstadoRuta estado;
    private List<Destino> destinos;

    // una ruta guardada sin destinos vuelve de mongo con la lista en null y rompia
    // el listado de rutas (y todo lo que recorre los destinos)
    public List<Destino> getDestinos() {
        return destinos == null ? List.of() : destinos;
    }

    public List<Entrega> getEntregas() {
        if(destinos == null) return List.of();
        return destinos.stream().map(Destino::getEntrega).toList();
    }

    // avance de la ruta para el dashboard: paradas donde la entidad ya respondio,
    // tanto si recibio la entrega como si aviso que no le llego
    public long paradasVisitadas() {
        return getEntregas().stream()
                .filter(e -> e != null && (e.getEstado() == EstadoEntrega.ENTREGADA
                        || e.getEstado() == EstadoEntrega.NO_RECIBIDA))
                .count();
    }

    // la primera parada del recorrido que todavia espera al camion (solo con la ruta en curso)
    public Optional<Destino> proximaParada() {
        if (estado != EstadoRuta.EN_CURSO) return Optional.empty();
        return getDestinos().stream()
                .filter(d -> d.getEntrega() != null && d.getEntrega().getEstado() == EstadoEntrega.EN_TRASLADO)
                .min(Comparator.comparing(Destino::getOrden, Comparator.nullsLast(Comparator.<Integer>naturalOrder())));
    }

    public void iniciarRecorrido() {
        camion.setEstado(EstadoCamion.OCUPADO);
        estado = EstadoRuta.EN_CURSO;
        getDestinos().forEach(d -> d.getEntrega().setEstado(EstadoEntrega.EN_TRASLADO));
    }

    public void completar() {
        estado = EstadoRuta.COMPLETADA;
        camion.setEstado(EstadoCamion.DISPONIBLE);
    }
}
