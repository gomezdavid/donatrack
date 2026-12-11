package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Puntaje;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;

import java.util.List;

// los parametros llegan en cada llamada (los configura el admin): los algoritmos son beans
// compartidos y no guardan estado entre corridas
public interface AlgoritmoAsignacionInterface {
    double calcularPuntaje(SubDonacion subdonacion, Necesidad necesidad, ParametrosMatchmaking parametros);

    List<Puntaje> filtrarNecesidades(SubDonacion subdonacion, List<Necesidad> necesidad, ParametrosMatchmaking parametros);

    TipoAlgoritmo getTipoAlgoritmo();

    default double calcularPuntaje(SubDonacion subdonacion, Necesidad necesidad) {
        return calcularPuntaje(subdonacion, necesidad, ParametrosMatchmaking.porDefecto());
    }

    default List<Puntaje> filtrarNecesidades(SubDonacion subdonacion, List<Necesidad> necesidades) {
        return filtrarNecesidades(subdonacion, necesidades, ParametrosMatchmaking.porDefecto());
    }

    default boolean esCandidata(SubDonacion subDonacion, Necesidad necesidad) {
        return necesidad.getPedido(subDonacion).isPresent();
    }
}
