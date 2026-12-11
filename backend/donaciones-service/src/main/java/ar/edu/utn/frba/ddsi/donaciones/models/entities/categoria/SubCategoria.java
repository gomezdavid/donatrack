package ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria;

import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import jakarta.persistence.*;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "subCategoria")
public class SubCategoria extends Autoincremental {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "categoria_id", referencedColumnName = "id")
    private Categoria categoria;

    @Column(name = "descripcion")
    private String    descripcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "unidadMinima")
    private Unidad    unidadMinima;
}
