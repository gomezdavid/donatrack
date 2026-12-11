package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Autoincremental;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "insignia")
public class Insignia extends Autoincremental {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id")
    private Donante donante;

    @Column(name = "nombre")
    private String nombre;

    @Column(name = "descripcion")
    private String descripcionMision;

    // categoria de la mision que la otorgo (Colaborador, Sostenedor o Transformador)
    @Column(name = "categoria")
    private String categoria;

    @Column(name = "fechaObtenida")
    private LocalDateTime fechaObtenida;

    // la decide el donante: solo las visibles aparecen en su perfil publico
    @Column(name = "visible")
    private Boolean visible;

    public boolean esVisible() {
        return Boolean.TRUE.equals(visible);
    }
}
