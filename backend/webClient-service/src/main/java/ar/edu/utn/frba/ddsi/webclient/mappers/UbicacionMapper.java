package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CamionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.CasaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.PedidoDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.camion.UbicacionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.CamionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.UbicacionResponse;

import java.util.List;
import java.util.Objects;

public class UbicacionMapper {

	// ub viene en null si el camion arranco la ruta pero todavia no mando su posicion:
	// el camion igual se lista y el mapa lo ubica cuando llega el primer reporte
	public static CamionDTO toCamionDTO(
			List<SubDonacionResponse> entregas,
			CamionResponse camion,
			UbicacionResponse ub
	) {
		List<PedidoDTO> pedidos = entregas.stream().filter(Objects::nonNull).map(UbicacionMapper::toPedido).toList();
		return new CamionDTO(
				camion.id(),
				camion.patente(),
				ub != null ? ub.latitud() : null,
				ub != null ? ub.longitud() : null,
				ub != null ? ub.velocidad() : null,
				ub != null ? ub.timestamp() : null,
				pedidos
		);
	}

	public static PedidoDTO toPedido(SubDonacionResponse sub) {
		return new PedidoDTO(
				sub.id(),
				sub.subCategoria() != null ? sub.subCategoria().nombre() : null,
				sub.cantidad(),
				sub.subCategoria() != null ? sub.subCategoria().unidad() : null,
				sub.beneficiarioId(),
				sub.fechaDonacion()
		);
	}

	public static UbicacionDTO toUbicacionDTO(UbicacionResponse ub) {
		return new UbicacionDTO(ub.camionId(), ub.latitud(), ub.longitud(), ub.velocidad(), ub.timestamp());
	}

	public static CasaDTO toCasaDTO(BeneficiarioResponse ben, List<PedidoDTO> pedidos) {
		return new CasaDTO(
				ben.razon(),
				ben.direccion() != null ? ben.direccion().direccion() : null,
				ben.direccion() != null ? ben.direccion().latitud() : null,
				ben.direccion() != null ? ben.direccion().longitud() : null,
				pedidos
		);
	}
}
