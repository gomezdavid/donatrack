package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

public record DonacionRequestUpdate(
        Long   donanteId,
        Long   representanteId,
        String descripcion
) {}
