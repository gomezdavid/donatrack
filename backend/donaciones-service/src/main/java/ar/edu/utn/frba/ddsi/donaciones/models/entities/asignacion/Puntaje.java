package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Objects;

@Setter
@Getter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "puntaje")
public class Puntaje extends Autoincremental {
    @ManyToOne
    @JoinColumn(name = "necesidad_id",referencedColumnName = "id")
    private Necesidad necesidad;

    @ManyToOne
    @JoinColumn(name = "coincidencia_id", referencedColumnName = "id")
    private Coincidencia coincidencia;

    @Column(name = "puntaje")
    private double puntaje;

    public static Puntaje promedio(List<Puntaje> puntajes) {
        double promedio = puntajes.stream()
                .mapToDouble(Puntaje::getPuntaje)
                .average()
                .orElse(0.0);

        return Puntaje.builder()
                .necesidad(puntajes.getFirst().getNecesidad())
                .coincidencia(null)
                .puntaje(promedio)
                .build();
    }
}