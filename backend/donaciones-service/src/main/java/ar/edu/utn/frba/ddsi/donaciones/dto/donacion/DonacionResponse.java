package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

import ar.edu.utn.frba.ddsi.donaciones.dto.Pagina;

public record DonacionResponse(
        Long   id,
        Long   donanteId,
        Long   representanteId,
        String descripcion,
        Pagina<SubDonacionResponse> subDonaciones
) {}
