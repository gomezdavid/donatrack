package ar.edu.utn.frba.ddsi.logistica.dto.graphql;

import ar.edu.utn.frba.ddsi.logistica.models.entities.ruta.EstadoRuta;

import java.time.LocalDate;
import java.util.List;

public record RutaGraphQLFilter(
        List<Long> ids,
        EstadoRuta estado,
        List<EstadoRuta> estados,
        Long camionId,
        Long beneficiarioId,
        Long entregaId,
        LocalDate fechaDesde,
        LocalDate fechaHasta
) {
    public static RutaGraphQLFilter vacio() {
        return new RutaGraphQLFilter(null, null, null, null, null, null, null, null);
    }

    public static RutaGraphQLFilter porId(Long id) {
        return new RutaGraphQLFilter(List.of(id), null, null, null, null, null, null, null);
    }

    public RutaGraphQLFilter conCamion(Long id) {
        return new RutaGraphQLFilter(ids, estado, estados, id, beneficiarioId, entregaId, fechaDesde, fechaHasta);
    }
}
