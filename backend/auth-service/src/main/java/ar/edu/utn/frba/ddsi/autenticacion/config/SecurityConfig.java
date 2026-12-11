package ar.edu.utn.frba.ddsi.autenticacion.config;

import ar.edu.utn.frba.ddsi.commons.auth.AccesoMetricas;
import ar.edu.utn.frba.ddsi.commons.auth.filters.JwtAuthFilter;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

	@Bean
	public JwtUtil jwtUtil(@Value("${jwt.secret}") String secret) {
		return new JwtUtil(secret);
	}

	// bcrypt para las contraseñas de los usuarios (ver ContrasenaHandler)
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http, JwtUtil jwtUtil,
			@Value("${METRICS_PASSWORD:}") String claveMetricas
	) throws Exception {
		http
				.csrf(AbstractHttpConfigurer::disable)
				// sin credenciales: 401 (si no se configura, spring devuelve 403)
				.exceptionHandling(ex -> ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
				.sessionManagement(
						session ->
								session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
				)
				.authorizeHttpRequests(auth -> {
					auth.requestMatchers(
							"/auth/login",
							"/auth/refresh",
							"/auth/service",
							"/auth/google"
					).permitAll();
					// /error es a donde spring reenvia cualquier error (400, 401, 500): si no se deja
					// pasar, el error real se pierde y todo sale como 403 Forbidden
					auth.requestMatchers("/error", "/actuator/health/**").permitAll();
					// las metricas solo las lee prometheus con su clave (ver AccesoMetricas)
					auth.requestMatchers("/actuator/prometheus").access(AccesoMetricas.conClave(claveMetricas));
					auth.anyRequest().authenticated();
				})
				.addFilterBefore(new JwtAuthFilter(jwtUtil), UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}
}
