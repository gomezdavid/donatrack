package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.home.DonDestacadaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad.NecesidadResponse;

import java.util.List;
import java.util.Map;

public class HomeMapper {

	public static List<DonDestacadaDTO> toResponse(
			List<SubDonacionResponse> subDonaciones,
			Map<Long, NecesidadResponse> necesidades
	) {
		return subDonaciones
				.stream()
				.map(subDonacion ->
					HomeMapper.toResponse(
							subDonacion,
							necesidades.get(subDonacion.necesidadId())
					)
				)
				.toList();
	}

	public static DonDestacadaDTO toResponse(
			SubDonacionResponse subDonacion,
			NecesidadResponse necesidad
	) {
		return new DonDestacadaDTO(
				subDonacion.subCategoria().descripcion(),
				necesidad != null ? necesidad.beneficiario().razon() : null,
				subDonacion.cantidad() + " " + subDonacion.subCategoria().unidad(),
				necesidad != null ? necesidad.beneficiario().direccion().direccion() : null,
				subDonacion.fechaDonacion()
		);
	}
}
