package ar.edu.utn.frba.ddsi.logistica.config;


import ar.edu.utn.frba.ddsi.commons.auth.clients.PrivateServerApiCaller;
import ar.edu.utn.frba.ddsi.commons.auth.AccesoMetricas;
import ar.edu.utn.frba.ddsi.commons.auth.filters.JwtAuthFilter;
import ar.edu.utn.frba.ddsi.commons.auth.utils.JwtUtil;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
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

	@Bean
	public PrivateServerApiCaller apiCaller() {return new PrivateServerApiCaller();}

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http, JwtUtil jwtUtil,
			@Value("${METRICS_PASSWORD:}") String claveMetricas,
			@Value("${spring.graphql.graphiql.enabled:false}") boolean graphiqlHabilitado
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
					// el generador de rutas externo no tiene nuestro JWT: el webhook
					// valida la firma HMAC del header X-Signature por su cuenta
					auth.requestMatchers(HttpMethod.POST, "/api/webhook").permitAll();
					// /error es a donde spring reenvia cualquier error (400, 401, 500): si no se deja
					// pasar, el error real se pierde y todo sale como 403 Forbidden
					auth.requestMatchers("/error", "/actuator/health/**").permitAll();
					// las metricas solo las lee prometheus con su clave (ver AccesoMetricas)
					auth.requestMatchers("/actuator/prometheus").access(AccesoMetricas.conClave(claveMetricas));
					// la pagina de graphiql es html estatico; las consultas que hace a /graphql
					// llevan el JWT que se carga en la solapa de headers
					if (graphiqlHabilitado)
						auth.requestMatchers("/graphiql", "/graphiql/**").permitAll();
					auth.anyRequest().authenticated();
				})
				.addFilterBefore(new JwtAuthFilter(jwtUtil), UsernamePasswordAuthenticationFilter.class);

		return http.build();
	}
}
