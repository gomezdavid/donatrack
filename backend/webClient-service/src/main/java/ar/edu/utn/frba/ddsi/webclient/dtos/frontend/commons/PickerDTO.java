package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.commons;

public record PickerDTO(
	// datos
	String nombre,
	Long id,

	// botones
	Integer pag
) {}
