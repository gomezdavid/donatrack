package ar.edu.utn.frba.ddsi.donaciones.controllers.graphql;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

// ayudas para los @BatchMapping: juntar los ids de todos los padres, hacer un solo select
// y repartir el resultado. Asi un listado de 50 filas con bienes son 2 consultas y no 51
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
            V valor = valores.get(claveForanea.apply(padre));
            if (valor != null) resultado.put(padre, valor);
        }
        return resultado;
    }

    // relacion a muchos: todos los padres reciben una lista (vacia si no tienen hijos)
    static <P, V> Map<P, List<V>> muchos(List<P> padres, Function<P, Long> id, Collection<V> hijos, Function<V, Long> idPadre) {
        Map<Long, List<V>> agrupados = hijos.stream().collect(Collectors.groupingBy(idPadre));
        Map<P, List<V>> resultado = new LinkedHashMap<>();
        for (P padre : padres)
            resultado.put(padre, agrupados.getOrDefault(id.apply(padre), List.of()));
        return resultado;
    }
}
