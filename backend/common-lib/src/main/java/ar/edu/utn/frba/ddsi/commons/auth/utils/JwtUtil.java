package ar.edu.utn.frba.ddsi.commons.auth.utils;


import ar.edu.utn.frba.ddsi.commons.auth.entities.Permiso;
import ar.edu.utn.frba.ddsi.commons.auth.entities.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class JwtUtil {
	public static final String AUTH_SERVICE = "auth-service";

	public static final String CLAIM_ROL      = "rol";
	public static final String CLAIM_TYPE     = "type";
	public static final String CLAIM_PERMISOS = "permisos";
	public static final String CLAIM_UID      = "uid";

	// Tipos Request
	public static final String TYPE_REFRESH = "refresh";
	public static final String TYPE_USER    = "user";
	public static final String TYPE_SERVICE = "service";

	// Expiraciones
	private static final long SERVICE_TOKEN_VALIDITY = 10 * 60 * 1000;
	private static final long ACCESS_TOKEN_VALIDITY  = 15 * 60 * 1000; // 15 min
	private static final long REFRESH_TOKEN_VALIDITY = 7 * 24 * 60 * 60 * 1000; // 7 días

	private final Key key;

	public JwtUtil(@Value("${jwt.secret}") String secret) {
		this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
	}

	public String generarAccessToken(Long userId, String username, List<Permiso> permisos, Rol rol) {
		List<String> permisosString = permisos.stream()
				.map(Enum::name)
				.collect(Collectors.toList());

		return Jwts.builder()
				.setIssuer(AUTH_SERVICE)
				.setSubject(username)
				.claim(CLAIM_TYPE, TYPE_USER)
				.claim(CLAIM_ROL, rol)
				.claim(CLAIM_PERMISOS, permisosString)
				.claim(CLAIM_UID, userId)
				.setIssuedAt(new Date())
				.setExpiration(new Date(System.currentTimeMillis() + ACCESS_TOKEN_VALIDITY))
				.signWith(key, SignatureAlgorithm.HS256)
				.compact();
	}

	public String generarServiceToken(String servicio, List<Permiso> permisos, Rol rol) {
		List<String> permisosString = permisos.stream()
				.map(Enum::name)
				.collect(Collectors.toList());

		return Jwts.builder()
				.setIssuer(AUTH_SERVICE)
				.setSubject(servicio)
				.claim(CLAIM_TYPE, TYPE_SERVICE)
				.claim(CLAIM_ROL, rol)
				.claim(CLAIM_PERMISOS, permisosString)
				.setIssuedAt(new Date())
				.setExpiration(new Date(System.currentTimeMillis() + SERVICE_TOKEN_VALIDITY))
				.signWith(key, SignatureAlgorithm.HS256)
				.compact();
	}


	public String generarRefreshToken(String username) {
		return Jwts.builder()
				.setIssuer(AUTH_SERVICE)
				.setSubject(username)
				.claim(CLAIM_TYPE, TYPE_REFRESH)
				.setIssuedAt(new Date())
				.setExpiration(new Date(System.currentTimeMillis() + REFRESH_TOKEN_VALIDITY))
				.signWith(key, SignatureAlgorithm.HS256)
				.compact();
	}


	public Claims parsearClaims(String token) {
		return Jwts.parserBuilder()
				.setSigningKey(key)
				.build()
				.parseClaimsJws(token)
				.getBody();
	}

	public String validarToken(String token) {
		return parsearClaims(token).getSubject();
	}
}