package ar.edu.utn.frba.ddsi.incentivos.dto;

import ar.edu.utn.frba.ddsi.incentivos.models.entities.donante.EstadoDonacion;

import java.time.LocalDateTime;

// evento que llega desde donaciones-service cuando hay novedad de una donacion del donante
public record EventoDonacionRequest(
        Long subdonacionId,
        LocalDateTime fecha,
        Double cantidad,
        String categoria,
        String subCategoria,
        EstadoDonacion estado,
        Long beneficiarioAsignadoId
) {}
