package ar.edu.utn.frba.ddsi.donaciones.dto.usuario;

public record DireccionRequest(
		String provincia,
		String calle,
		Long   altura
) {
}
