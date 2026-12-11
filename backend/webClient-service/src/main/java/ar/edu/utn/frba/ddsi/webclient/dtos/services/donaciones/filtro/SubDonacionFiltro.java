package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.filtro;

import lombok.Builder;

import java.time.LocalDate;

@Builder
public record SubDonacionFiltro(
        Long necesidadId,
        Long subCategoriaId,
        Long categoriaId,

        LocalDate fechaInicio,
        LocalDate fechaFin,
        String estado
) {
}
