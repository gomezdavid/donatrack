package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.home;

public record DonEntregadaDTO(
		Long id,
		String nombre,
		String unidad,
		Double cantidad,
		String nombreBeneficiario
) {
}
