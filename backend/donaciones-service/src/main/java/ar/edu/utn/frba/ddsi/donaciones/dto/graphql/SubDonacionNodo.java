package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.donacion.EstadoDonacion;

import java.time.LocalDateTime;

// fila plana de la subdonacion: solo columnas propias y ids de lo relacionado. Lo demas
// (subcategoria, bienes, historial, donacion, necesidad) lo resuelve el controller en lote
// y unicamente si la consulta lo pide
public record SubDonacionNodo(
        Long id,
        EstadoDonacion estado,
        LocalDateTime fechaAlta,
        Double cantidad,
        Double pesoKG,
        Double volumenM3,
        Long donacionId,
        Long subCategoriaId,
        Long pedidoId,
        Long necesidadId,
        Long donanteId,
        Long beneficiarioId
) {}
