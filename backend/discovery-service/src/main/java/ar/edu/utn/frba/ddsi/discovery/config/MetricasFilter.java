package ar.edu.utn.frba.ddsi.discovery.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

// /actuator/prometheus solo lo lee prometheus, con basic auth (usuario "prometheus" y la clave de
// METRICS_PASSWORD). Igual que en media-service: este servicio no usa spring security, asi que lo cuida este filtro; en los demas
// servicios es AccesoMetricas de common-lib. Sin clave configurada no entra nadie
@Component
public class MetricasFilter extends OncePerRequestFilter {
    private static final String USUARIO = "prometheus";

    private final String clave;

    public MetricasFilter(@Value("${METRICS_PASSWORD:}") String clave) {
        this.clave = clave;
    }

    // servlet path + path info ya vienen normalizados por tomcat (sin ;parametros ni // de mas)
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String ruta = request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo());
        return !ruta.startsWith("/actuator/prometheus");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (autorizado(request.getHeader("Authorization"))) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader("WWW-Authenticate", "Basic realm=\"metricas\"");
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
    }

    private boolean autorizado(String header) {
        if (clave == null || clave.isBlank() || header == null || !header.regionMatches(true, 0, "Basic ", 0, 6))
            return false;
        try {
            byte[] credenciales = Base64.getDecoder().decode(header.substring(6).trim());
            return MessageDigest.isEqual((USUARIO + ":" + clave).getBytes(StandardCharsets.UTF_8), credenciales);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
