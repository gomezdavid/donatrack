package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.filtro;

import java.time.LocalDate;

public record DonacionFiltro(
        Integer donanteId,
        Integer representanteId,

        LocalDate fechaInicio,
        LocalDate fechaFin
) {
}
