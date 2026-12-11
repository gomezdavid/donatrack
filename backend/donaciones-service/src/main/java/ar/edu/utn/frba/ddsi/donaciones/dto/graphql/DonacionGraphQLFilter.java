package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

import java.time.LocalDate;
import java.util.List;

public record DonacionGraphQLFilter(
        List<Long> ids,
        Long donanteId,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        EstadoDonacion estadoSubDonacion,
        String texto
) {
    public static DonacionGraphQLFilter vacio() {
        return new DonacionGraphQLFilter(null, null, null, null, null, null);
    }

    public static DonacionGraphQLFilter porId(Long id) {
        return new DonacionGraphQLFilter(List.of(id), null, null, null, null, null);
    }
}
