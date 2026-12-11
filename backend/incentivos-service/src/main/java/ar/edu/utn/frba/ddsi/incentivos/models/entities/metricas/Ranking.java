package ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Autoincremental;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.mision.YearMonthConverter;
import jakarta.persistence.*;
import lombok.*;

import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

// ranking mensual de donantes mas activos
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "ranking")
public class Ranking extends Autoincremental {
    @Convert(converter = YearMonthConverter.class)
    @Column(name = "periodo")
    private YearMonth periodo;

    @OneToMany(mappedBy = "ranking", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("misionesCumplidas DESC, id ASC") // sino al leerlo de la base el orden no esta garantizado
    private List<RankingEntry> top = new ArrayList<>();
}
