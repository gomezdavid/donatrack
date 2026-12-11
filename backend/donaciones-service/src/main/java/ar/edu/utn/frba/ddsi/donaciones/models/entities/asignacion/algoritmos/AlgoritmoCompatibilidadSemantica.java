package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.algoritmos;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.ParametrosMatchmaking;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.Puntaje;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion.TipoAlgoritmo;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.Bien;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.SubDonacion;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@AllArgsConstructor
@Component
public class AlgoritmoCompatibilidadSemantica implements AlgoritmoAsignacionInterface {

    @Override
    public double calcularPuntaje(SubDonacion subDonacion, Necesidad necesidad, ParametrosMatchmaking parametros) {
        List<String> nombreBienes   = subDonacion.getBienes().stream().map(Bien::getDescripcion).toList();
        String descripcionNecesidad = necesidad.getDescripcion();

        Pedido pedido = necesidad.getPedido(subDonacion). orElse(null);
        if (pedido == null) return 0;

        double cantidadRequerida = pedido.getCantidadObjetivo();
        double cantidadDonada = subDonacion.getCantidad();

        double similitudTextual   = calcularSimilitudTextual(nombreBienes, descripcionNecesidad);
        double coberturaDeVolumen = calcularCoberturaDeVolumen(cantidadDonada, cantidadRequerida);
        double tipoNecesidad      = necesidad.esRecurrente() ? 0.5 : 1;

        return parametros.puntajeSemantico(similitudTextual, coberturaDeVolumen, tipoNecesidad);
    }

    @Override
    public TipoAlgoritmo getTipoAlgoritmo() {
        return TipoAlgoritmo.COMPATIBILIDAD_SEMANTICA;
    }



    public double calcularSimilitudTextual(List<String> nombres, String descripcion) {
        double puntajes = nombres
                .stream()
                .mapToDouble(
                        nombre -> {
                            double distancia = distanciaLevenshtein(nombre, descripcion);
                            int max = Math.max(nombre.length(), descripcion.length());
                            if (max == 0) return 1.0;
                            return 1.0 - (distancia / max);
                        }
                )
                .sum();

        return puntajes / nombres.size();
    }

    public double calcularCoberturaDeVolumen(double cantidadDonada, double cantidadRequerida) {
        double ratio;
        if (cantidadRequerida > 0) ratio = cantidadDonada / cantidadRequerida;
        else return 0;
        if (ratio <= 1) return ratio;
        return 1.0/ratio;

    }

    private double distanciaLevenshtein(String s1, String s2) {
        s1 = s1.toLowerCase();
        s2 = s2.toLowerCase();

        int[][] matriz = new int[s1.length() + 1][s2.length() + 1];

        for (int i = 0; i <= s1.length(); i++) matriz[i][0] = i;
        for (int j = 0; j <= s2.length(); j++) matriz[0][j] = j;

        for (int i = 1; i <= s1.length(); i++) {
            for (int j = 1; j <= s2.length(); j++) {
                int costo = s1.charAt(i - 1) == s2.charAt(j - 1) ? 0 : 1;

                matriz[i][j] = Math.min(
                        Math.min(
                                matriz[i - 1][j] + 1,
                                matriz[i][j - 1] + 1
                        ),
                        matriz[i - 1][j - 1] + costo
                );
            }
        }

        return matriz[s1.length()][s2.length()];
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

