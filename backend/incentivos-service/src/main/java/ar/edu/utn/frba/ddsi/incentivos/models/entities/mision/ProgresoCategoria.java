package ar.edu.utn.frba.ddsi.incentivos.models.entities.mision;

import lombok.Getter;

import java.util.ArrayList;
import java.util.List;

@Getter
public class ProgresoCategoria {

    private final DefinicionCategoria definicion;
    private final List<ProgresoMision> progresos;
    private Integer indiceActual = 0;

    public ProgresoCategoria(DefinicionCategoria definicion, List<ProgresoMision> progresos) {
        this.definicion = definicion;
        this.progresos = progresos;
        int i = 0;
        while (i < progresos.size() && progresos.get(i).estaCompletada()) i++;
        this.indiceActual = i;
    }

    public ProgresoMision getMisionActual() {
        if (progresos == null || indiceActual >= progresos.size()) return null;
        return progresos.get(indiceActual);
    }

    public List<ProgresoMision> misionesCompletadas() {
        List<ProgresoMision> out = new ArrayList<>();
        for (int i = 0; i < indiceActual && i < progresos.size(); i++) {
            out.add(progresos.get(i));
        }
        return out;
    }

    public boolean terminada() {
        return progresos == null || indiceActual >= progresos.size();
    }

    public boolean avanzar() {
        indiceActual++;
        return !terminada();
    }

    public String getNombre() {
        return definicion.getNombre();
    }
}