package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Puntaje;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@AllArgsConstructor
@Component
public class AlgoritmoPrioridad implements AlgoritmoAsignacionInterface {

    @Override
    public double calcularPuntaje(SubDonacion subDonacion, Necesidad necesidad, ParametrosMatchmaking parametros){
        Long cantidad = necesidad.getBeneficiario().getCantActual();
        return parametros.puntajeSubAtendidos(cantidad != null ? cantidad : 0L);
    }

    @Override
    public TipoAlgoritmo getTipoAlgoritmo() {
        return TipoAlgoritmo.PRIORIDAD_SUBATENDIDOS;
    }

    @Override
    public List<Puntaje> filtrarNecesidades(SubDonacion subDonacion, List<Necesidad> necesidades, ParametrosMatchmaking parametros) {
        return necesidades
                .stream()
                .filter(n -> esCandidata(subDonacion, n))
                .map(n -> new Puntaje(n, null, calcularPuntaje(subDonacion, n, parametros)))
                .sorted(Comparator.comparingDouble(Puntaje::getPuntaje).reversed())
                .limit(10)
                .toList();
    }

}




