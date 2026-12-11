package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "coincidencia")
public class Coincidencia extends Autoincremental {
    @ManyToOne
    @JoinColumn(name = "subDonacion_id", referencedColumnName = "id")
    private SubDonacion subDonacion;

    @ManyToOne
    @JoinColumn(name = "ranking_id", referencedColumnName = "id")
    private Ranking ranking;

    @OneToMany(mappedBy = "coincidencia", fetch = FetchType.EAGER, cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Puntaje> puntajes; // maximo 10

    @Enumerated(EnumType.STRING)
    @Column(name = "algoritmo")
    private TipoAlgoritmo algoritmo;


    public void actualizarPuntajes(List<Puntaje> nuevosPuntajes) {
	    List<Puntaje> combinados = new ArrayList<>();
        combinados.addAll(puntajes);
        combinados.addAll(nuevosPuntajes);

        puntajes = combinados
                .stream()
                .sorted(Comparator.comparingDouble(Puntaje::getPuntaje).reversed())
                .limit(10)
                .toList();

        puntajes.forEach(p -> p.setCoincidencia(this));
    }
}
