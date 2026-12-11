package ar.edu.utn.frba.ddsi.donaciones.models.entities.asignacion;

import ar.edu.utn.frba.ddsi.commons.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.donaciones.models.Autoincremental;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Locale;

// constantes de los algoritmos de matchmaking que configura el admin (entrega 2):
// a1, a2 y a3 son los pesos de compatibilidad semantica y tienen que sumar 1;
// alfa es el factor de suavizado de prioridad a sub-atendidos
@Getter
@NoArgsConstructor
@Entity
@Table(name = "parametros_matchmaking")
public class ParametrosMatchmaking extends Autoincremental {

    // los valores de ejemplo de la consigna
    public static final double PESO_TEXTUAL_DEFAULT     = 0.4;
    public static final double PESO_VOLUMEN_DEFAULT     = 0.4;
    public static final double PESO_TIPO_DEFAULT        = 0.2;
    public static final double FACTOR_SUAVIZADO_DEFAULT = 0.1;

    // margen para el redondeo de los decimales que llegan del formulario
    private static final double TOLERANCIA = 0.001;

    @Column(name = "pesoTextual")
    private Double pesoTextual;      // a1

    @Column(name = "pesoVolumen")
    private Double pesoVolumen;      // a2

    @Column(name = "pesoTipo")
    private Double pesoTipo;         // a3

    @Column(name = "factorSuavizado")
    private Double factorSuavizado;  // alfa

    public ParametrosMatchmaking(Double pesoTextual, Double pesoVolumen, Double pesoTipo, Double factorSuavizado) {
        actualizar(pesoTextual, pesoVolumen, pesoTipo, factorSuavizado);
    }

    public static ParametrosMatchmaking porDefecto() {
        return new ParametrosMatchmaking(
                PESO_TEXTUAL_DEFAULT, PESO_VOLUMEN_DEFAULT, PESO_TIPO_DEFAULT, FACTOR_SUAVIZADO_DEFAULT);
    }

    // si algo no cumple no se toca nada: tira BusinessException con el motivo
    public void actualizar(Double pesoTextual, Double pesoVolumen, Double pesoTipo, Double factorSuavizado) {
        validarPeso("textual (a1)", pesoTextual);
        validarPeso("del volumen (a2)", pesoVolumen);
        validarPeso("del tipo (a3)", pesoTipo);

        double suma = pesoTextual + pesoVolumen + pesoTipo;
        if (Math.abs(suma - 1.0) > TOLERANCIA)
            throw new BusinessException(String.format(Locale.ROOT,
                    "los pesos a1, a2 y a3 tienen que sumar 1 y suman %.3f", suma));

        if (factorSuavizado == null)
            throw new BusinessException("el factor de suavizado (α) es obligatorio");
        // con alfa = 1 una sola donacion ya baja el puntaje al 50%: mas que eso no suaviza nada
        if (factorSuavizado.isNaN() || factorSuavizado <= 0 || factorSuavizado > 1)
            throw new BusinessException("el factor de suavizado (α) tiene que ser mayor a 0 y como máximo 1");

        this.pesoTextual = pesoTextual;
        this.pesoVolumen = pesoVolumen;
        this.pesoTipo = pesoTipo;
        this.factorSuavizado = factorSuavizado;
    }

    // Ssem = a1·χ1² + a2·χ2 + a3·χ3 (la similitud textual va al cuadrado, como en el polinomio de la consigna:
    // castiga mas las descripciones que se parecen poco)
    public double puntajeSemantico(double similitudTextual, double coberturaDeVolumen, double tipoNecesidad) {
        return pesoTextual * similitudTextual * similitudTextual + pesoVolumen * coberturaDeVolumen + pesoTipo * tipoNecesidad;
    }

    // Ssub = 1 / (1 + α·CantDonacionesTrimestre)
    public double puntajeSubAtendidos(long cantidadDonacionesTrimestre) {
        return 1.0 / (1 + factorSuavizado * cantidadDonacionesTrimestre);
    }

    private static void validarPeso(String nombre, Double peso) {
        if (peso == null)
            throw new BusinessException("el peso " + nombre + " es obligatorio");
        if (peso.isNaN() || peso < 0 || peso > 1)
            throw new BusinessException("el peso " + nombre + " tiene que estar entre 0 y 1");
    }
}
