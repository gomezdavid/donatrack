package ar.edu.utn.frba.ddsi.webclient.config;

import ar.edu.utn.frba.ddsi.commons.auth.AccesoMetricas;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;

@EnableMethodSecurity(prePostEnabled = true)
@Configuration
public class SecurityConfig {
	private static final Logger log = LoggerFactory.getLogger(SecurityConfig.class);

	// que puede cargar el navegador: lo nuestro, leaflet (unpkg), los mapas de openstreetmap y la
	// fuente de google. Los templates usan scripts y estilos inline, por eso el 'unsafe-inline';
	// si se suma un recurso de otro dominio hay que agregarlo aca o el navegador lo bloquea
	static final String CONTENT_SECURITY_POLICY = String.join("; ",
			"default-src 'self'",
			"script-src 'self' 'unsafe-inline' https://unpkg.com",
			"style-src 'self' 'unsafe-inline' https://unpkg.com https://fonts.googleapis.com",
			"font-src 'self' data: https://fonts.gstatic.com",
			"img-src 'self' data: blob: https://unpkg.com https://*.tile.openstreetmap.org",
			"connect-src 'self'",
			"object-src 'none'",
			"base-uri 'self'",
			"form-action 'self'",
			"frame-ancestors 'none'"
	);

	@Bean
	public AuthenticationManager authManager(HttpSecurity http) throws Exception {
		return http.getSharedObject(AuthenticationManagerBuilder.class).build();
	}

	@Bean
	public SecurityFilterChain securityFilterChain(
			HttpSecurity http,
			@Value("${METRICS_PASSWORD:}") String claveMetricas
	) throws Exception {
		http
				// csrf queda prendido (el token se guarda en la sesion). Los forms con th:action lo
				// llevan solos como campo oculto _csrf; un form con action="..." a secas o un fetch
				// por POST sin el token terminan en 403 (ver documentacion/seguridad.md)
				.csrf(Customizer.withDefaults())
				.headers(headers -> headers
						.contentSecurityPolicy(csp -> csp.policyDirectives(CONTENT_SECURITY_POLICY))
						.referrerPolicy(referrer -> referrer.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
						.permissionsPolicyHeader(permisos -> permisos.policy("camera=(), microphone=(), geolocation=(), payment=()"))
				)
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/actuator/health/**").permitAll()
						// las metricas solo las lee prometheus con su clave (ver AccesoMetricas)
						.requestMatchers("/actuator/prometheus").access(AccesoMetricas.conClave(claveMetricas))
						.requestMatchers(
								"/", "/home", "/legal", "/acceso", "/acceso/**",
								"/login", "/register", "/login/oauth2/code/google",
								"/css/**", "/js/**", "/images/**", "/assets/**",
								"/favicon.ico", "/error", "/mapa", "/galeria",
								"/galeria/imagen/**"
						).permitAll()
						// perfil publico del donante: nombre, categoria e insignias que eligio mostrar
						.requestMatchers("/donantes/*").permitAll()
						.requestMatchers("/admin", "/admin/**").access(rolRequerido("ADMINISTRADOR"))
						.requestMatchers("/donante", "/donante/**").access(rolRequerido("DONANTE"))
						.requestMatchers("/beneficiario", "/beneficiario/**").access(rolRequerido("BENEFICIARIO"))
						.anyRequest().denyAll()
				)
				.exceptionHandling(ex -> ex
						.authenticationEntryPoint((request, response, exception) -> {
							// prometheus no sigue redirects al login: le contestamos 401
							if (request.getRequestURI().startsWith("/actuator/")) {
								response.sendError(401);
								return;
							}
							HttpSession session = request.getSession(false);
							if (session != null && session.getAttribute("rol") != null) {
								response.sendError(403);
							} else {
								response.sendRedirect("/acceso/login?unauthorized=true");
							}
						})
						.accessDeniedHandler((request, response, exception) -> {
							if (exception instanceof CsrfException) {
								log.warn("POST rechazado por CSRF (sin token o vencido): {} {}", request.getMethod(), request.getRequestURI());
								// lo normal es una pagina que quedo abierta y se vencio la sesion: que vuelva a entrar
								HttpSession session = request.getSession(false);
								if (session == null || session.getAttribute("rol") == null) {
									response.sendRedirect("/acceso/login?vencida=true");
									return;
								}
							}
							response.sendError(403);
						})
				);

		return http.build();
	}

	private AuthorizationManager<RequestAuthorizationContext> rolRequerido(String rolEsperado) {
		return (authentication, context) -> {
			HttpSession session = context.getRequest().getSession(false);
			boolean autorizado = session != null
					&& rolEsperado.equals(String.valueOf(session.getAttribute("rol")));
			return new AuthorizationDecision(autorizado);
		};
	}
}
