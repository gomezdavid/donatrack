package ar.edu.utn.frba.ddsi.logistica.controllers.graphql;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// ayudas para los @BatchMapping: juntar los ids de todas las filas, hacer una sola consulta
// y repartir el resultado entre los padres
final class Lotes {
    private Lotes() {}

    static <P> Set<Long> ids(Collection<P> padres, Function<P, Long> id) {
        return padres.stream().map(id).filter(Objects::nonNull).collect(Collectors.toSet());
    }

    static <V> Map<Long, V> porId(Collection<V> valores, Function<V, Long> id) {
        Map<Long, V> mapa = new HashMap<>();
        valores.forEach(v -> mapa.put(id.apply(v), v));
        return mapa;
    }

    // relacion a uno: los padres sin valor quedan afuera del mapa y graphql devuelve null
    static <P, V> Map<P, V> uno(List<P> padres, Function<P, Long> claveForanea, Map<Long, V> valores) {
        Map<P, V> resultado = new LinkedHashMap<>();
        for (P padre : padres) {
            Long clave = claveForanea.apply(padre);
            V valor = clave == null ? null : valores.get(clave);
            if (valor != null) resultado.put(padre, valor);
        }
        return resultado;
    }
}
