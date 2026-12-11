package ar.edu.utn.frba.ddsi.webclient.mappers;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class BeneficiarioMapper {

	public static Map<String, String> toEstadoLegible(List<String> estados) {
		var m = new LinkedHashMap<String, String>();
		estados.forEach(
				estado -> m.put(estado, toEstadoNecesidadLegible(estado))
		);
		return m;
	}

	private static String toEstadoNecesidadLegible(String estadoEnum) {
		String normal = estadoEnum.toLowerCase().replace("_", "");
		return switch (normal) {
				case "enproceso" -> "En proceso";
				case "completada" -> "Completada";
				case "finalizada" -> "Finalizada";
				default -> normal;
		};
	}

}
