package ar.edu.utn.frba.ddsi.logistica.models.repositories;

import ar.edu.utn.frba.ddsi.logistica.dto.graphql.CamionNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.EntregaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.ParadaNodo;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaGraphQLFilter;
import ar.edu.utn.frba.ddsi.logistica.dto.graphql.RutaNodo;

import java.util.Collection;
import java.util.List;
import java.util.Map;

// lecturas para graphql. Las referencias (camion de la entrega, camion y destinos de la ruta)
// no se resuelven en la consulta principal: se buscan aparte, para todas las filas de una vez
public interface ConsultasGraphQLRepository {
    List<EntregaNodo> buscarEntregas(EntregaGraphQLFilter filtro, int pagina, int tamano);

    long contarEntregas(EntregaGraphQLFilter filtro);

    List<EntregaNodo> entregasPorId(Collection<Long> ids);

    List<RutaNodo> buscarRutas(RutaGraphQLFilter filtro, int pagina, int tamano);

    long contarRutas(RutaGraphQLFilter filtro);

    // id de entrega -> id de su camion (las que no tienen camion no aparecen)
    Map<Long, Long> camionesDeEntregas(Collection<Long> entregaIds);

    // id de ruta -> id de su camion
    Map<Long, Long> camionesDeRutas(Collection<Long> rutaIds);

    // id de ruta -> sus paradas ordenadas
    Map<Long, List<ParadaNodo>> paradasDeRutas(Collection<Long> rutaIds);

    List<CamionNodo> camionesPorId(Collection<Long> ids);
}
