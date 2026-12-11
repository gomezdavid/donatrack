package ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion;

import java.util.List;

// sede de una entidad beneficiaria en el mapa, con las donaciones que le llegan o le llegaron
public record CasaDTO(
		String razon,
		String direccion,
		Double latitud,
		Double longitud,
		List<PedidoDTO> pedidos
) {
}
