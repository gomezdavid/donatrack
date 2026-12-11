package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

public record PedidoNodo(
        Long id,
        Long necesidadId,
        Long subCategoriaId,
        Double cantidadObjetivo,
        Double cantidadActual
) {
    // misma tolerancia que Pedido.seCumpleObjetivo()
    public Boolean cumplido() {
        if (cantidadObjetivo == null || cantidadActual == null) return false;
        return cantidadObjetivo - cantidadActual < 0.0001d;
    }
}
