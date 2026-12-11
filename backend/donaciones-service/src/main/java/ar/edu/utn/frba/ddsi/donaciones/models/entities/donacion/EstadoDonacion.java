package ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

// diagrama de estados de la donacion (entrega 2): cada estado sabe a cuales puede pasar.
// el camino normal es Deposito -> Asignado -> ListoEntrega -> EnTraslado -> Entregado
public enum EstadoDonacion {
    Deposito,
    Asignado,
    ListoEntrega,
    EnTraslado,
    Entregado,
    EntregaFallida,
    Vencido;

    // con switch y no con un cuerpo por constante: asi cada constante sigue siendo del enum (lo
    // necesita hibernate) y si se agrega un estado sin sumarlo aca no compila
    public Set<EstadoDonacion> siguientes() {
        return switch (this) {
            // recien ingresada: el matchmaking la asigna o el admin la marca vencida
            case Deposito -> EnumSet.of(Asignado, Vencido);
            // logistica la mete en una ruta; el admin puede sacarla del pedido o marcarla
            // vencida (todavia esta fisicamente en el deposito)
            case Asignado -> EnumSet.of(ListoEntrega, Deposito, Vencido);
            // ya esta en una ruta planificada: solo sale cuando el camion arranca
            case ListoEntrega -> EnumSet.of(EnTraslado);
            // la entidad confirma la recepcion o la entrega no se pudo hacer
            case EnTraslado -> EnumSet.of(Entregado, EntregaFallida);
            // vuelve al deposito: se replanifica para la misma entidad (Asignado), queda libre
            // para otra asignacion (Deposito) o, si se vencio en el camino, se marca vencida
            case EntregaFallida -> EnumSet.of(Asignado, Deposito, Vencido);
            case Entregado, Vencido -> Collections.emptySet();
        };
    }

    public boolean puedePasarA(EstadoDonacion nuevo) {
        return nuevo != null && siguientes().contains(nuevo);
    }

    public boolean esFinal() {
        return siguientes().isEmpty();
    }
}
