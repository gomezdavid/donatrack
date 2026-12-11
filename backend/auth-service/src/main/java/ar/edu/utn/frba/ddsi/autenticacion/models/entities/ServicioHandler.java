package ar.edu.utn.frba.ddsi.autenticacion.models.entities;

import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.exceptions.BadRequestException;
import lombok.RequiredArgsConstructor;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ServicioHandler {

	private final Environment environment;

	private static final Map<String, List<Permiso>> PERMISOS = Map.of(
			"donaciones-service",
			List.of(),
			"incentivos-service",
			List.of(),
			"logistica-service",
			List.of(),
			"notificaciones-service",
			List.of(),
			"webClient-service",
			List.of(),
			// el workflow de n8n que calcula el ranking mensual: pide datos a incentivos y le devuelve el ranking
			"n8n-service",
			List.of()
	);

	public Servicio getServicio(String nombre) {
		if(!PERMISOS.containsKey(nombre))
			throw new BadRequestException("servicio inválido");
		return new Servicio(nombre, PERMISOS.get(nombre));
	}

	public void validarServicio(String servicio, String secret) {
		if (servicio == null || secret == null)
			throw new BadRequestException("request servicio inválida");

		String propertyKey    = "services.secrets." + servicio;
		String expectedSecret = environment.getProperty(propertyKey);

		if (expectedSecret == null || expectedSecret.isBlank())
			throw new BadRequestException("servicio no registrado");

		boolean iguales = MessageDigest.isEqual(
				expectedSecret.getBytes(StandardCharsets.UTF_8),
				secret.getBytes(StandardCharsets.UTF_8)
		);

		if(!iguales)
			throw new BadRequestException("token servicio inválido");
	}

}
