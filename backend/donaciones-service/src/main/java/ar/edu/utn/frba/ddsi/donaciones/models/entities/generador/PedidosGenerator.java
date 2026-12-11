package ar.edu.utn.frba.ddsi.donaciones.models.entities.generador;

import ar.edu.utn.frba.ddsi.donaciones.dto.necesidad.PedidoRequestCreate;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.categoria.SubCategoria;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Necesidad;
import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.Pedido;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PedidosGenerator {

    public static void generarPedidos(
            Necesidad necesidad,
            List<PedidoRequestCreate> requests,
            Map<Long, SubCategoria> requestsXSubCategorias
    ) {
        List<Pedido> pedidos = new ArrayList<>();

        requests.forEach(r ->
                {
                    pedidos.add(Pedido.builder()
                            .necesidad(necesidad)
                            .subCategoria(requestsXSubCategorias.get(r.subCategoriaId()))
                            .cantidadObjetivo(r.objetivo())
                            .cantidadActual(0.0)
                            .subDonaciones(new ArrayList<>())
                            .build()
                    );
                }
        );

        necesidad.setPedidos(pedidos);
    }
}
