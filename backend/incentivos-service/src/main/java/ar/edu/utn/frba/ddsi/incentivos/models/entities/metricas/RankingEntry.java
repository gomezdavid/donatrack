package ar.edu.utn.frba.ddsi.incentivos.models.entities.metricas;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Autoincremental;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "ranking_entry")
public class RankingEntry extends Autoincremental {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ranking_id", nullable = false)
    private Ranking ranking;

    @Column(name = "donanteId")
    private Long donanteId;

    @Column(name = "nombre")
    private String nombre;

    @Column(name = "misionesCumplidas")
    private Integer misionesCumplidas;
}
