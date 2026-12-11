package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.SubDonacion;
import jakarta.persistence.*;
import lombok.Getter;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.Set;

@Getter
@Entity
@Table(name = "progreso_racha")
@DiscriminatorValue("RACHA")
public class ProgresoRacha extends ProgresoMision {

    @ElementCollection
    @CollectionTable(name = "progreso_racha_meses",
            joinColumns = @JoinColumn(name = "progreso_id"))
    private Set<YearMonth> mesesConDonacion = new HashSet<>();

    public ProgresoRacha() {
    }

    public ProgresoRacha(DefinicionMision definicion) {
        this.definicion = definicion;
    }

    @Override
    public void registrarDonacion(SubDonacion sub) {
        if (estaCompletada()) return;
        LocalDate fecha = sub.getFecha() != null ? sub.getFecha().toLocalDate() : LocalDate.now();
        mesesConDonacion.add(YearMonth.from(fecha));
        if (estaCompletada()) fechaCompletado = LocalDateTime.now();
    }

    @Override
    public Integer progresoActual() { return mesesConDonacion.size(); }

    @Override
    public boolean estaCompletada() {
        return mesesConDonacion.size() >= progresoTotal();
    }

    @Override
    public void resetear() {
        mesesConDonacion.clear();
        fechaCompletado = null;
    }

    public void chequearVigencia() {
        if (estaCompletada()) return;
        YearMonth mesPasado = YearMonth.now().minusMonths(1);
        if (!mesesConDonacion.contains(mesPasado) && !mesesConDonacion.isEmpty()) {
            resetear();
        }
    }
}