package ar.edu.utn.frba.ddsi.donaciones.dto.filtro;

import java.time.LocalDate;

public record DonacionFiltro(
        Integer donanteId,
        Integer representanteId,

        LocalDate fechaInicio,
        LocalDate fechaFin
) {
}
