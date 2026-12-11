package ar.edu.utn.frba.ddsi.donaciones.dto.filtro;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;
import lombok.Builder;

import java.time.LocalDate;
import java.util.List;

@Builder
public record SubDonacionFiltro(
        Long necesidadId,
		Long beneficiarioId,
        Long subCategoriaId,
        Long categoriaId,
        Long donanteId,

        LocalDate fechaInicio,
        LocalDate fechaFin,
        EstadoDonacion estado,
        String donanteNombre,
        List<Long> ids,
        List<Long> beneficiarioIds,
        List<EstadoDonacion> estados
) {
}
