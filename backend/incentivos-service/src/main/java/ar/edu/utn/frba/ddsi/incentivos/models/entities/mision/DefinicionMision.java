package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;


import ar.edu.utn.frba.ddsi.incentivos.models.entities.Autoincremental;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Persistente;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Setter
@Getter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "mision")
public class DefinicionMision extends Autoincremental {
    @Column(name = "nombre")
    private String nombre;

    @Column(name = "descripcion")
    private String descripcion;

    @Column(name = "objetivo")
    private Integer objetivo;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo")
    private TipoProgreso tipoProgreso;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "categoria_id")
    private DefinicionCategoria categoria;

    public ProgresoMision crearProgreso() {
        return switch (tipoProgreso) {
            case COMPLETITUD -> new ProgresoCompletitud(this);
            case RACHA -> new ProgresoRacha(this);
            case DONACIONES_EXITOSAS -> new ProgresoDonacionesExitosas(this);
            case HABIL_DONADOR -> new ProgresoHabilDonador(this);
        };
    }

}
