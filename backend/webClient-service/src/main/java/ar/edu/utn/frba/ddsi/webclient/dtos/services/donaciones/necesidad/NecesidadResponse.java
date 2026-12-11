package ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.necesidad;

import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;

import java.time.LocalDate;

public record NecesidadResponse(
        Long   id,
        BeneficiarioResponse beneficiario,
        String descripcion,

        String estado,

        LocalDate fechaInicio,
        LocalDate fechaFinalizacion,

        Pagina<PedidoResponse> pedidos
)
{
	public String estadoNombre() {
		if (estado == null) return "";
		return estado
				.replaceAll("([a-z0-9])([A-Z])", "$1 $2")
				.replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2")
				.toLowerCase();
	}
}
