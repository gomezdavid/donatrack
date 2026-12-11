package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

import java.time.LocalDate;
import java.util.List;

// todos los campos son opcionales: los que vienen en null no filtran
public record SubDonacionGraphQLFilter(
        List<Long> ids,
        Long donacionId,
        Long donanteId,
        Long beneficiarioId,
        Long necesidadId,
        Long categoriaId,
        Long subCategoriaId,
        EstadoDonacion estado,
        List<EstadoDonacion> estados,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        String texto
) {
    public static SubDonacionGraphQLFilter vacio() {
        return new SubDonacionGraphQLFilter(null, null, null, null, null, null, null, null, null, null, null, null);
    }

    public static SubDonacionGraphQLFilter porId(Long id) {
        return vacio().conIds(List.of(id));
    }

    public SubDonacionGraphQLFilter conIds(List<Long> nuevos) {
        return new SubDonacionGraphQLFilter(nuevos, donacionId, donanteId, beneficiarioId, necesidadId, categoriaId,
                subCategoriaId, estado, estados, fechaDesde, fechaHasta, texto);
    }

    public SubDonacionGraphQLFilter conDonante(Long id) {
        return new SubDonacionGraphQLFilter(ids, donacionId, id, beneficiarioId, necesidadId, categoriaId,
                subCategoriaId, estado, estados, fechaDesde, fechaHasta, texto);
    }

    public SubDonacionGraphQLFilter conBeneficiario(Long id) {
        return new SubDonacionGraphQLFilter(ids, donacionId, donanteId, id, necesidadId, categoriaId,
                subCategoriaId, estado, estados, fechaDesde, fechaHasta, texto);
    }
}
