package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.EstadoDonacion;
import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.SubDonacion;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@Getter
@Entity
@Table(name = "progreso_exitosas")
@DiscriminatorValue("DONACIONES_EXITOSAS")
public class ProgresoDonacionesExitosas extends ProgresoMision {

    @ElementCollection
    @CollectionTable(name = "progreso_exitosas_entregas",
            joinColumns = @JoinColumn(name = "progreso_id"))
    @Column(name = "subdonacion_id")
    private Set<Long> idsEntregadas = new HashSet<>();

    public ProgresoDonacionesExitosas() {
    }

    public ProgresoDonacionesExitosas(DefinicionMision definicion) {
        this.definicion = definicion;
    }

    @Override
    public void registrarDonacion(SubDonacion sub) {
        if (estaCompletada()) return;
        if (sub.getEstado() == EstadoDonacion.Entregado && sub.getId() != null)
            idsEntregadas.add(sub.getId());
        if (estaCompletada()) fechaCompletado = LocalDateTime.now();
    }

    @Override
    public Integer progresoActual() { return idsEntregadas.size(); }

    @Override
    public boolean estaCompletada() {
        return idsEntregadas.size() >= progresoTotal();
    }
}