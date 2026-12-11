package ar.edu.utn.frba.ddsi.logistica.dto.graphql;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;

import java.time.LocalDate;
import java.util.List;

// todos los campos son opcionales: los que vienen en null no filtran
public record EntregaGraphQLFilter(
        List<Long> ids,
        EstadoEntrega estado,
        List<EstadoEntrega> estados,
        Long donanteId,
        Long beneficiarioId,
        Long camionId,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        String texto
) {
    public static EntregaGraphQLFilter vacio() {
        return new EntregaGraphQLFilter(null, null, null, null, null, null, null, null, null);
    }

    public static EntregaGraphQLFilter porId(Long id) {
        return new EntregaGraphQLFilter(List.of(id), null, null, null, null, null, null, null, null);
    }

    public EntregaGraphQLFilter conDonante(Long id) {
        return new EntregaGraphQLFilter(ids, estado, estados, id, beneficiarioId, camionId, fechaDesde, fechaHasta, texto);
    }

    public EntregaGraphQLFilter conBeneficiario(Long id) {
        return new EntregaGraphQLFilter(ids, estado, estados, donanteId, id, camionId, fechaDesde, fechaHasta, texto);
    }

    public EntregaGraphQLFilter conCamion(Long id) {
        return new EntregaGraphQLFilter(ids, estado, estados, donanteId, beneficiarioId, id, fechaDesde, fechaHasta, texto);
    }
}
