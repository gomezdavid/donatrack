package ar.edu.utn.frba.ddsi.commons.auth.filters;

import ar.edu.utn.frba.ddsi.commons.auth.dto.UserAuthDTO;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;


public class JwtAuthFilter extends OncePerRequestFilter {

	private final JwtUtil jwtUtil;

	public JwtAuthFilter(JwtUtil jwtUtil) {
		this.jwtUtil = jwtUtil;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			@NonNull HttpServletResponse response,
			@NonNull FilterChain filterChain
	) throws ServletException, IOException {
		String header = request.getHeader("Authorization");
		if(header == null || !header.startsWith("Bearer ")){
			filterChain.doFilter(request, response);
			return;
		}

		String token = header.substring(7);

		try {
			Claims claims = jwtUtil.parsearClaims(token);

			if (JwtUtil.TYPE_REFRESH.equals(claims.get(JwtUtil.CLAIM_TYPE))) {
				response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token inválido");
				return;
			}

			List<GrantedAuthority> authorities = construirAuthorities(claims);

			var auth = new UsernamePasswordAuthenticationToken(
					construirUser(claims), null, authorities
			);

			SecurityContextHolder.getContext().setAuthentication(auth);
		} catch (Exception e) {
			response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Token inválido");
			return;
		}

		filterChain.doFilter(request, response);
	}

	private List<GrantedAuthority> construirAuthorities(Claims claims) {
		List<GrantedAuthority> authorities = new ArrayList<>();

		String rol = claims.get(JwtUtil.CLAIM_ROL, String.class);

		if (rol != null)
			authorities.add(new SimpleGrantedAuthority("ROLE_" + rol));

		List<?> permisos = claims.get(JwtUtil.CLAIM_PERMISOS, List.class);
		if (permisos != null)
			permisos.forEach(
					permiso -> authorities.add(
							new SimpleGrantedAuthority(String.valueOf(permiso))
					)
			);

		return authorities;
	}

	private UserAuthDTO construirUser(Claims claims) {
		Number number = claims.get(JwtUtil.CLAIM_UID, Number.class);
		return new UserAuthDTO(
				number == null ? null : number.longValue(),
				claims.getSubject()
		);
	}

	@Override
	protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
		return false;
	}
}
