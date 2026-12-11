package ar.edu.utn.frba.ddsi.webclient.mappers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante.DonacionRealizadaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante.EntidadRegistradaDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.donante.FiltroOpcionDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.beneficiario.BeneficiarioResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.categoria.CategoriaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.UbicacionResponse;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

public class DonanteMapper {

	public static final Map<String, String> ETIQUETA_TO_ESTADO = Map.of(
			"Deposito",       "En depósito",
			"Asignado",       "Asignada",
			"ListoEntrega",   "Lista para entregar",
			"EnTraslado",     "En traslado",
			"Entregado",      "Entregada",
			"EntregaFallida", "Entrega fallida",
			"Vencido",        "Vencida"
	);

	public static EntidadRegistradaDTO toEntidadRegistradaDTO(BeneficiarioResponse beneficiario) {
		String tipo = beneficiario.tipoEntidad() != null
				? beneficiario.tipoEntidad().replace('_', ' ').toLowerCase()
				: "Entidad beneficiaria";
		String ubicacion = beneficiario.direccion() != null ? beneficiario.direccion().direccion() : "";
		return new EntidadRegistradaDTO(beneficiario.id(), beneficiario.razon(), tipo, ubicacion);
	}

	public static String toClaveEstado(String estado) {
		return switch (estado) {
			case "Entregado"      -> "entregado";
			case "EnTraslado"     -> "en-transito";
			case "EntregaFallida" -> "fallida";
			case "Vencido"        -> "vencido";
			case null, default    -> "pendiente";
		};
	}

	public static DonacionRealizadaDTO toDonacionRealizadaDTO(
			SubDonacionResponse s,
			List<CategoriaResponse> categoriasCatalogo,
			String mediaId
	) {
		String estadoNorm = toClaveEstado(s.estado());
		String estadoEtiqueta = s.estado() != null ? ETIQUETA_TO_ESTADO.getOrDefault(s.estado(), s.estado()) : "";
		String categoria = s.subCategoria() == null || s.subCategoria().categoriaId() == null
				? null
				: categoriasCatalogo.stream()
				  .filter(c -> s.subCategoria().categoriaId().equals(c.id()))
				  .map(CategoriaResponse::descripcion)
				  .findFirst()
				  .map(String::toLowerCase)
				  .orElse(null);

		List<String> subcats = s.subCategoria() != null
				? s.subCategoria().descripcion() != null
				  ? List.of(s.subCategoria().descripcion().toLowerCase())
				  : List.of()
				: List.of();

		return new DonacionRealizadaDTO(
				s.id(),
				(categoria != null ? categoria : "") + (subcats.isEmpty() ? "" : " - " + subcats.getFirst()),
				s.beneficiarioNombre(),
				s.fechaDonacion(),
				s.cantidad() != null ? String.valueOf(s.cantidad()) : null,
				estadoNorm,
				estadoEtiqueta,
				categoria,
				subcats,
				mediaId != null ? "/donante/imagenes/" + mediaId : null
		);
	}

	public static FiltroOpcionDTO toFiltroOpcion(CategoriaResponse cat) {
		return new FiltroOpcionDTO(String.valueOf(cat.id()), cat.descripcion());
	}

	public static List<FiltroOpcionDTO> toFiltroOpcion(List<CategoriaResponse> cats) {
		return cats.stream().map(DonanteMapper::toFiltroOpcion).toList();
	}

}
