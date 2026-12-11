package ar.edu.utn.frba.ddsi.incentivos.dto;

// periodo en formato yyyy-MM
public record DonacionesPorMesResponse(
        String periodo,
        long cantidad
){}
