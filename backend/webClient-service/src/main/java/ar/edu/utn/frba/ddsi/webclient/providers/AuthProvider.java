package ar.edu.utn.frba.ddsi.webclient.providers;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.acceso.LoginRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.AuthResponseDTO;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.auth.Permiso;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.usuario.Rol;
import ar.edu.utn.frba.ddsi.webclient.exceptions.AuthenticationServiceUnavailableException;
import ar.edu.utn.frba.ddsi.webclient.exceptions.ServerDownException;
import ar.edu.utn.frba.ddsi.webclient.services.AccessService;
import ar.edu.utn.frba.ddsi.webclient.utils.JwtClaimsReader;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class AuthProvider implements AuthenticationProvider {
	private final AccessService accessService;
	private final JwtClaimsReader jwtClaimsReader;

	public AuthProvider(AccessService accessService, JwtClaimsReader jwtClaimsReader) {
		this.accessService = accessService;
		this.jwtClaimsReader = jwtClaimsReader;
	}

	@Override
	public Authentication authenticate(Authentication authentication) throws AuthenticationException {
		String username = authentication.getName();
		String password = authentication.getCredentials().toString();

		try {
			AuthResponseDTO authResponse = accessService.login(new LoginRequest(username, password));

			if (authResponse == null)
				throw new BadCredentialsException("Usuario o contraseña inválidos");

			ServletRequestAttributes attributes = (ServletRequestAttributes)RequestContextHolder.currentRequestAttributes();
			HttpServletRequest request = attributes.getRequest();

			request.getSession().setAttribute("accessToken", authResponse.accessToken());
			request.getSession().setAttribute("refreshToken", authResponse.refreshToken());
			request.getSession().setAttribute("username", username);


			Claims claims = jwtClaimsReader.leerClaims(authResponse.accessToken());

			Rol rol = Rol.valueOf(claims.get(JwtClaimsReader.CLAIM_ROL, String.class));
			List<Permiso> permisos = ((List<?>) claims.get(JwtClaimsReader.CLAIM_PERMISOS, List.class)).stream()
					.map(String::valueOf)
					.map(Permiso::valueOf)
					.collect(Collectors.toList());

			request.getSession().setAttribute("rol", rol);
			request.getSession().setAttribute("permisos", permisos);

			List<GrantedAuthority> authorities = new ArrayList<>();
			permisos.forEach(permiso -> authorities.add(new SimpleGrantedAuthority(permiso.name())));
			authorities.add(new SimpleGrantedAuthority("ROLE_" + rol.name()));

			return new UsernamePasswordAuthenticationToken(username, password, authorities);

		} catch (ServerDownException e) {
			throw new AuthenticationServiceUnavailableException(
					"El servicio de autenticación no está disponible", e);
		}
		catch (RuntimeException e) {
			throw new BadCredentialsException("Error en el sistema de autenticación: " + e.getMessage());
		}
	}

	@Override
	public boolean supports(Class<?> authentication) {
		return authentication.equals(UsernamePasswordAuthenticationToken.class);
	}
}
