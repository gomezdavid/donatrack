package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;

public record DonacionResponse(
        Long   id,
        Long   donanteId,
        Long   representanteId,
        String descripcion,
        Pagina<SubDonacionResponse> subDonaciones
) {}
