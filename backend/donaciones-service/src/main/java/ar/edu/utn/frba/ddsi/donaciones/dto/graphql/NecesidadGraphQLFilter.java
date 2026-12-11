package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;

import java.time.LocalDate;
import java.util.List;

public record NecesidadGraphQLFilter(
        List<Long> ids,
        Long beneficiarioId,
        EstadoNecesidad estado,
        Long subCategoriaId,
        Boolean recurrente,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        String texto
) {
    public static NecesidadGraphQLFilter vacio() {
        return new NecesidadGraphQLFilter(null, null, null, null, null, null, null, null);
    }

    public static NecesidadGraphQLFilter porId(Long id) {
        return new NecesidadGraphQLFilter(List.of(id), null, null, null, null, null, null, null);
    }

    public NecesidadGraphQLFilter conBeneficiario(Long id) {
        return new NecesidadGraphQLFilter(ids, id, estado, subCategoriaId, recurrente, fechaDesde, fechaHasta, texto);
    }
}
