package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario;

public record DireccionRequest(
		String provincia,
		String calle,
		Long   altura
) {
}
