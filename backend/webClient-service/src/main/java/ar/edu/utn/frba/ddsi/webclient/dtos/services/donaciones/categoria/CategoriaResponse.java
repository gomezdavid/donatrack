package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;

public record CategoriaResponse(
        Long   id,
        String descripcion,
        String atributo,
        Pagina<SubCategoriaResponse> subcategorias
) {
	public String nombre() {
		return descripcion;
	}
}
