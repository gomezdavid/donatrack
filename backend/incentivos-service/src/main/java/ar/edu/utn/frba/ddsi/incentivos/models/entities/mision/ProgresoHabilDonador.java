package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.SubDonacion;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Entity
@Table(name = "progreso_habil_donador")
@DiscriminatorValue("HABIL")

public class ProgresoHabilDonador extends ProgresoMision {
    @Column(name = "mejorMarca")
    private Double mejorMarca = 0.0;

    // hibernate lo necesita para leerlo de la base (los otros progresos ya lo tenian)
    protected ProgresoHabilDonador() {}

    public ProgresoHabilDonador(DefinicionMision definicion) {
        this.definicion = definicion;
    }

    @Override
    public void registrarDonacion(SubDonacion sub) {
        if (estaCompletada()) return;
        if (sub.getCantidad() != null && sub.getCantidad() > mejorMarca)
            mejorMarca = sub.getCantidad().doubleValue();
        if (estaCompletada()) fechaCompletado = LocalDateTime.now();
    }

    @Override public Integer progresoActual() { return mejorMarca.intValue(); }
    @Override public boolean estaCompletada() { return mejorMarca >= definicion.getObjetivo(); }
}