package ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion;


import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donante.Donante;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "donacion")
public class Donacion extends Autoincremental {
    @ManyToOne
    @JoinColumn(name = "donante_id", referencedColumnName = "id")
    private Donante donante;

    @ManyToOne
    @JoinColumn(name = "representante_id", referencedColumnName = "id")
    private Donante representante;

    @Column(name = "fecha")
    private LocalDate fecha;

    @Column(name = "descripcion")
    private String descripcion;

    @OneToMany(mappedBy = "donacion")
    private List<SubDonacion> subDonaciones;
}
