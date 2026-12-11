package ar.edu.utn.frba.ddsi.commons.auth;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

// /actuator/prometheus deja ver nombres de endpoints, errores y uso de cada servicio: solo lo
// lee prometheus, con basic auth (usuario "prometheus" y la clave de METRICS_PASSWORD).
// Va con basic y no con bearer porque el JwtAuthFilter rechaza cualquier bearer que no sea un JWT.
// Si la clave no esta configurada no entra nadie
public final class AccesoMetricas {
	public static final String USUARIO = "prometheus";

	private AccesoMetricas() {}

	public static AuthorizationManager<RequestAuthorizationContext> conClave(String clave) {
		return (authentication, context) -> new AuthorizationDecision(autorizado(context.getRequest(), clave));
	}

	public static boolean autorizado(HttpServletRequest request, String clave) {
		if (clave == null || clave.isBlank())
			return false;

		String header = request.getHeader("Authorization");
		if (header == null || !header.regionMatches(true, 0, "Basic ", 0, 6))
			return false;

		String credenciales;
		try {
			credenciales = new String(Base64.getDecoder().decode(header.substring(6).trim()), StandardCharsets.UTF_8);
		} catch (IllegalArgumentException e) {
			return false;
		}

		// comparacion en tiempo constante, igual que los secretos de servicio
		return MessageDigest.isEqual(
				(USUARIO + ":" + clave).getBytes(StandardCharsets.UTF_8),
				credenciales.getBytes(StandardCharsets.UTF_8)
		);
	}
}
