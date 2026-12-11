package ar.edu.utn.frba.ddsi.gateway.config;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class RateLimitFilterTest {
    private final AtomicLong reloj = new AtomicLong();
    private SimpleMeterRegistry metricas;
    private RateLimitFilter filtro;

    @BeforeEach
    void setUp() {
        metricas = new SimpleMeterRegistry();
        // 60 por minuto = una ficha por segundo, con rafaga de 3
        filtro = new RateLimitFilter(true, 60, 3, metricas, reloj::get);
    }

    private MockHttpServletResponse pedir(String ip, String path) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setRemoteAddr(ip);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filtro.doFilter(request, response, new MockFilterChain());
        return response;
    }

    @Test
    void dejaPasarLaRafagaYDespuesCortaCon429YRetryAfter() throws Exception {
        for (int i = 0; i < 3; i++)
            assertEquals(200, pedir("1.1.1.1", "/donaciones-service/beneficiarios").getStatus());

        MockHttpServletResponse cortado = pedir("1.1.1.1", "/donaciones-service/beneficiarios");
        assertEquals(429, cortado.getStatus());
        assertEquals("1", cortado.getHeader("Retry-After"));
        assertEquals(1.0, metricas.get("gateway.rate_limit.rechazos").counter().count());
    }

    @Test
    void cadaIpTieneSuPropioBalde() throws Exception {
        for (int i = 0; i < 3; i++) pedir("1.1.1.1", "/auth-service/auth/login");
        assertEquals(429, pedir("1.1.1.1", "/auth-service/auth/login").getStatus());
        assertEquals(200, pedir("2.2.2.2", "/auth-service/auth/login").getStatus());
    }

    @Test
    void lasFichasSeRecarganConElTiempo() throws Exception {
        for (int i = 0; i < 3; i++) pedir("1.1.1.1", "/media-service/health");
        assertEquals(429, pedir("1.1.1.1", "/media-service/health").getStatus());

        reloj.addAndGet(TimeUnit.SECONDS.toNanos(1));
        assertEquals(200, pedir("1.1.1.1", "/media-service/health").getStatus());
        assertEquals(429, pedir("1.1.1.1", "/media-service/health").getStatus());
    }

    @Test
    void elActuatorNoCuenta() throws Exception {
        for (int i = 0; i < 10; i++) {
            MockHttpServletResponse response = pedir("1.1.1.1", "/actuator/health");
            assertEquals(200, response.getStatus());
            assertNull(response.getHeader("Retry-After"));
        }
    }

    @Test
    void apagadoNoLimitaNada() throws Exception {
        filtro = new RateLimitFilter(false, 60, 1, metricas, reloj::get);
        for (int i = 0; i < 10; i++)
            assertEquals(200, pedir("1.1.1.1", "/logistica-service/camiones").getStatus());
    }
}
