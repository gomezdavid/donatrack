package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.*;
import java.util.stream.Collectors;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "ranking")
public class Ranking extends Autoincremental {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "subDonacion_id", referencedColumnName = "id")
    private SubDonacion subDonacion;

    @OneToMany(mappedBy = "ranking", fetch = FetchType.EAGER)
    private List<Coincidencia> coincidencias;


    public static Ranking newRanking(SubDonacion subDonacion, List<TipoAlgoritmo> algoritmos) {
        Ranking ranking = new Ranking();
        ranking.subDonacion = subDonacion;
        ranking.coincidencias = algoritmos
                .stream()
                .map(algoritmo -> new Coincidencia(subDonacion, ranking, new ArrayList<>(10), algoritmo))
                .toList();
        return ranking;
    }

    public List<Puntaje> getTop10() {
        long totalAlgoritmos = coincidencias.size();

        Map<Long, List<Puntaje>> puntajesPorNecesidadId = coincidencias.stream()
                .flatMap(coincidencia -> coincidencia.getPuntajes().stream())
                .collect(Collectors.groupingBy(p -> p.getNecesidad().getId()));

        return puntajesPorNecesidadId.values().stream()
                .filter(puntajes -> puntajes.size() == totalAlgoritmos)
                .map(Puntaje::promedio)
                .sorted(Comparator.comparingDouble(Puntaje::getPuntaje).reversed())
                .limit(10)
                .toList();
    }

    public void actualizarCoincidencia(TipoAlgoritmo algoritmo, List<Puntaje> puntajes) {
        Coincidencia coincidencia = coincidencias
                .stream()
                .filter(c -> Objects.equals(c.getAlgoritmo(), algoritmo))
                .findFirst()
                .orElseThrow(() -> new BusinessException("tipo de algoritmo inválido"));

        coincidencia.actualizarPuntajes(puntajes);
    }

}
