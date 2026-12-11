package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.SubDonacion;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

@NoArgsConstructor
@Getter
@Entity
@Table(name = "progreso_completitud")
@DiscriminatorValue("COMPLETITUD")
public class ProgresoCompletitud extends ProgresoMision {

    @ElementCollection
    @CollectionTable(name = "progreso_completitud_categorias",
            joinColumns = @JoinColumn(name = "progreso_id"))
    @Column(name = "categoria")
    private Set<String> categoriasDonadas = new HashSet<>();

    public ProgresoCompletitud(DefinicionMision definicion) {
        this.definicion = definicion;
    }

    @Override
    public void registrarDonacion(SubDonacion sub) {
        if (estaCompletada()) return;
        if (sub.getCategoria() != null)
            categoriasDonadas.add(sub.getCategoria().toLowerCase());
        if (estaCompletada()) fechaCompletado = LocalDateTime.now();
    }

    @Override
    public Integer progresoActual() { return categoriasDonadas.size(); }

    @Override
    public boolean estaCompletada() {
        return categoriasDonadas.size() >= progresoTotal();
    }
}