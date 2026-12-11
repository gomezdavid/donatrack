package ar.edu.utn.frba.ddsi.donaciones.dto.graphql;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record NecesidadNodo(
        Long id,
        String descripcion,
        EstadoNecesidad estado,
        LocalDate fechaInicio,
        LocalDate fechaFinalizacion,
        Long beneficiarioId,
        LocalDateTime fechaAlta
) {
    // misma regla que Necesidad.esRecurrente()
    public Boolean recurrente() {
        return fechaFinalizacion != null;
    }
}
