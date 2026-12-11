package ar.edu.utn.frba.ddsi.gateway.config;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/**
 * Rate limit del gateway: un balde de fichas en memoria por ip de cliente (sin redis).
 * Cada ip arranca con "burst" fichas, cada pedido gasta una y se recargan a "requests-per-minute"
 * por minuto. Sin fichas se responde 429 con Retry-After.
 */
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private static final int MAX_CLIENTES = 10_000;
    private static final int LIMPIAR_CADA = 256;

    private final ConcurrentHashMap<String, Balde> baldes = new ConcurrentHashMap<>();
    private final AtomicInteger pedidosDesdeLimpieza = new AtomicInteger();
    private final boolean habilitado;
    private final int rafaga;
    private final double fichasPorNano;
    private final LongSupplier reloj;
    private final Counter rechazos;

    @Autowired
    public RateLimitFilter(
            @Value("${app.rate-limit.enabled:true}") boolean habilitado,
            @Value("${app.rate-limit.requests-per-minute:1200}") int pedidosPorMinuto,
            @Value("${app.rate-limit.burst:200}") int rafaga,
            MeterRegistry metricas
    ) {
        this(habilitado, pedidosPorMinuto, rafaga, metricas, System::nanoTime);
    }

    RateLimitFilter(boolean habilitado, int pedidosPorMinuto, int rafaga, MeterRegistry metricas, LongSupplier reloj) {
        this.habilitado = habilitado;
        this.rafaga = Math.max(1, rafaga);
        this.fichasPorNano = Math.max(1, pedidosPorMinuto) / (double) TimeUnit.MINUTES.toNanos(1);
        this.reloj = reloj;
        // para ver en grafana cuando se empieza a cortar trafico
        this.rechazos = Counter.builder("gateway.rate_limit.rechazos")
                .description("pedidos rechazados por el rate limit del gateway")
                .register(metricas);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // los health checks y el scrape de prometheus no cuentan
        return !habilitado || request.getRequestURI().startsWith("/actuator/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long ahora = reloj.getAsLong();
        limpiarCadaTanto(ahora);

        // tomcat ya la resolvio desde X-Forwarded-For (server.forward-headers-strategy=native)
        String ip = request.getRemoteAddr();
        Balde balde = baldes.computeIfAbsent(ip, clave -> new Balde(rafaga, ahora));

        long esperaNanos = balde.tomarFicha(ahora, rafaga, fichasPorNano);
        if (esperaNanos > 0) {
            rechazos.increment();
            rechazar(response, Math.max(1, (long) Math.ceil(esperaNanos / (double) TimeUnit.SECONDS.toNanos(1))));
            return;
        }
        chain.doFilter(request, response);
    }

    private void limpiarCadaTanto(long ahora) {
        if (pedidosDesdeLimpieza.incrementAndGet() % LIMPIAR_CADA != 0 && baldes.size() < MAX_CLIENTES) return;
        // un balde que ya se lleno de nuevo es igual a uno nuevo: sacarlo no cambia nada
        baldes.entrySet().removeIf(entrada -> entrada.getValue().estaLleno(ahora, rafaga, fichasPorNano));
        // si aun asi hay demasiadas ips preferimos olvidar los limites antes que rechazar a todos
        if (baldes.size() >= MAX_CLIENTES) baldes.clear();
    }

    private void rechazar(HttpServletResponse response, long segundos) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(segundos));
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"error\":\"rate_limit_exceeded\",\"message\":\"Demasiadas solicitudes. Reintentá más tarde.\"}");
    }

    private static final class Balde {
        private double fichas;
        private long ultimaRecarga;

        private Balde(int capacidad, long ahora) {
            this.fichas = capacidad;
            this.ultimaRecarga = ahora;
        }

        /** devuelve 0 si pudo tomar una ficha, o cuantos nanos faltan para la proxima */
        private synchronized long tomarFicha(long ahora, int capacidad, double fichasPorNano) {
            recargar(ahora, capacidad, fichasPorNano);
            if (fichas >= 1) {
                fichas -= 1;
                return 0;
            }
            return (long) Math.ceil((1 - fichas) / fichasPorNano);
        }

        private synchronized boolean estaLleno(long ahora, int capacidad, double fichasPorNano) {
            recargar(ahora, capacidad, fichasPorNano);
            return fichas >= capacidad;
        }

        private void recargar(long ahora, int capacidad, double fichasPorNano) {
            long transcurrido = Math.max(0, ahora - ultimaRecarga);
            fichas = Math.min(capacidad, fichas + transcurrido * fichasPorNano);
            ultimaRecarga = ahora;
        }
    }
}
