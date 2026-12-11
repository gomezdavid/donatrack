package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

import java.util.List;

public record DonacionRequestCreate(
        Long   donanteId,
        Long   representanteId,
        String descripcion,
        List<BienRequestCreate> bienes
) {}
