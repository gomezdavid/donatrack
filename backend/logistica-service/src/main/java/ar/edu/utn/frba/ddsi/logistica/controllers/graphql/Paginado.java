package ar.edu.utn.frba.ddsi.logistica.controllers.graphql;

import ar.edu.utn.frba.ddsi.logistica.dto.graphql.PaginaGraphQL;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BadRequestException;
import graphql.schema.DataFetchingFieldSelectionSet;

import java.util.List;
import java.util.function.LongSupplier;

record Paginado(int pagina, int tamano) {
    static final int TAMANO_MAXIMO = 100;

    static Paginado de(Integer pagina, Integer tamano) {
        int numero = pagina == null ? 0 : pagina;
        int cantidad = tamano == null ? 10 : tamano;
        if (numero < 0 || cantidad < 1 || cantidad > TAMANO_MAXIMO)
            throw new BadRequestException("La página debe ser positiva y el tamaño debe estar entre 1 y " + TAMANO_MAXIMO + ".");
        return new Paginado(numero, cantidad);
    }

    <T> PaginaGraphQL<T> vacia() {
        return new PaginaGraphQL<>(List.of(), pagina, tamano, 0, 0L);
    }

    // el count es otra consulta: solo se hace si el cliente pidio totalPag o totalElementos
    <T> PaginaGraphQL<T> armar(List<T> elementos, DataFetchingFieldSelectionSet seleccion, LongSupplier contar) {
        if (!seleccion.contains("totalPag") && !seleccion.contains("totalElementos"))
            return new PaginaGraphQL<>(elementos, pagina, tamano, null, null);

        long total = contar.getAsLong();
        int totalPag = (int) ((total + tamano - 1) / tamano);
        return new PaginaGraphQL<>(elementos, pagina, tamano, totalPag, total);
    }
}
