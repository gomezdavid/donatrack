package ar.edu.utn.frba.ddsi.donaciones.dto.donacion;

public record BienRequestUpdate(
        //String foto,
        String descripcion,

        Double cantidad,
        Double pesoKG,
        Double volumenM3
) {}
