package ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada;

public record DonacionAsignadaDTO(
        Long id,
        Long donanteId,
        Long beneficiarioId,

        String direccion,
        Double latitud,
        Double longitud,

        Double pesoKg,
        Double volumenM3,
        Double cantidad
) {}
