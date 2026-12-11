package ar.edu.utn.frba.ddsi.logistica.models.entities.camion;

import ar.edu.utn.frba.ddsi.logistica.models.Persistente;
import dev.morphia.annotations.Entity;
import dev.morphia.annotations.Reference;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDateTime;
import java.util.Comparator;

@NoArgsConstructor
@Getter
@Setter
@SuperBuilder
@Entity("ubicaciones")
public class UbicacionCamion extends Persistente {
    // la mas reciente es la de mayor timestamp y, si dos reportes traen el mismo, la ultima que
    // se guardo (el id sale de una secuencia). es el mismo criterio que usa el repositorio al
    // ordenar, asi el listado de ultimas posiciones y /{camionId} no se contradicen
    public static final Comparator<UbicacionCamion> MAS_RECIENTE_PRIMERO = Comparator
            .comparing(UbicacionCamion::getTimestamp, Comparator.nullsFirst(Comparator.<LocalDateTime>naturalOrder()))
            .thenComparing(UbicacionCamion::getId, Comparator.nullsFirst(Comparator.<Long>naturalOrder()))
            .reversed();

    @Reference
    private Camion camion;
    private Double latitud;
    private Double longitud;
    private Double velocidad;
    private LocalDateTime timestamp;
}
