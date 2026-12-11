package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Autoincremental;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Persistente;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;


@AllArgsConstructor
@NoArgsConstructor
@Setter
@Getter
@Entity
@Table(name = "categoria")
public class DefinicionCategoria extends Autoincremental {
    @Column(name = "nombre", unique = true)
    private String nombre;

    @OneToMany(mappedBy = "categoria", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<DefinicionMision> misiones;
}
