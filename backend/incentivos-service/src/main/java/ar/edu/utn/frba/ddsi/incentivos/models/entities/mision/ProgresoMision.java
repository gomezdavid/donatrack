package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.Autoincremental;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.Persistente;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.Donante;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.SubDonacion;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "progreso_mision")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "tipo", discriminatorType = DiscriminatorType.STRING)
public abstract class ProgresoMision extends Autoincremental {
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donante_id")
    private Donante donante;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "mision_id")
    protected DefinicionMision definicion;

    @Column(name = "fecha_completado")
    protected LocalDateTime fechaCompletado;

    public DefinicionMision getDefinicion(){return definicion; }

    public void setDonante(Donante donante) { this.donante = donante; }
    public LocalDateTime getFechaCompletado() { return fechaCompletado; }
    public Integer progresoTotal() { return definicion.getObjetivo(); }
    public abstract void registrarDonacion(SubDonacion sub);
    public abstract boolean estaCompletada();
    public abstract Integer progresoActual();
    public void resetear() {}
}