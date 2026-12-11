package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion;

public record BienRequestUpdate(
        String foto,
        String descripcion,

        Double cantidad,
        Double pesoKG,
        Double volumenM3
) {}
