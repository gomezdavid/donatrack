package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria;

public record SubCategoriaResponse(
        Long   id,
		Long   categoriaId,
        String descripcion,
        String unidad
) {
	public String nombre() {
		return descripcion;
	}
}
