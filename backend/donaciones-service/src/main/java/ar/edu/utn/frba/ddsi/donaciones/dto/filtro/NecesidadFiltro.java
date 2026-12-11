package ar.edu.utn.frba.ddsi.donaciones.dto.filtro;

import ar.edu.utn.frba.ddsi.donaciones.models.entities.necesidad.EstadoNecesidad;

import java.time.LocalDate;
import java.util.List;

public record NecesidadFiltro(
	List<Long> ids,
	Long subCategoriaId,
	Long beneficiarioId,
	LocalDate fechaInicio,
	EstadoNecesidad estado,
	Boolean recurrente,
	String descripcion
) {}
