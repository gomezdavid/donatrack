package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

public record DonacionRequestUpdate(
        Long   donanteId,
        Long   representanteId,
        String descripcion
) {}
