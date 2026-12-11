package ar.edu.utn.frba.ddsi.webclient.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/** Fixed-window limiter for requests reaching the browser-facing BFF. */
// la ip sale de getRemoteAddr(): con server.forward-headers-strategy=framework es la del cliente
// (X-Forwarded-For) y no la del proxy de render. Corre despues del ForwardedHeaderFilter porque
// no tiene @Order
@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private static final int MAX_TRACKED_CLIENTS = 10_000;

    private final ConcurrentHashMap<String, ClientWindow> clients = new ConcurrentHashMap<>();
    // ultima ventana (minuto) en la que se limpio el mapa
    private final AtomicLong lastCleanupWindow = new AtomicLong(-1);
    private final int requestsPerMinute;
    private final boolean enabled;

    public RateLimitFilter(
            @Value("${app.rate-limit.requests-per-minute:120}") int requestsPerMinute,
            @Value("${app.rate-limit.enabled:true}") boolean enabled
    ) {
        this.requestsPerMinute = Math.max(1, requestsPerMinute);
        this.enabled = enabled;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!enabled) return true;
        String path = request.getRequestURI();
        return path.startsWith("/assets/") || path.startsWith("/css/")
                || path.startsWith("/js/") || path.startsWith("/actuator/")
                || path.equals("/donante/camiones/posiciones")
                || path.equals("/donante/incentivos/fragmento")
                || path.equals("/beneficiario/camiones/posiciones");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        long window = currentWindow();
        String clientId = request.getRemoteAddr();
        cleanupWhenWindowChanges(window);
        ClientWindow clientWindow = clients.get(clientId);

        if (clientWindow == null) {
            if (clients.size() >= MAX_TRACKED_CLIENTS) {
                reject(response, 60);
                return;
            }
            ClientWindow candidate = new ClientWindow(window);
            ClientWindow existing = clients.putIfAbsent(clientId, candidate);
            clientWindow = existing == null ? candidate : existing;
        }

        if (!clientWindow.allow(window, requestsPerMinute)) {
            reject(response, (int) (60 - (System.currentTimeMillis() / 1000) % 60));
            return;
        }
        chain.doFilter(request, response);
    }

    // antes se limpiaba cada 256 clientes nuevos: con pocos clientes las entradas viejas quedaban
    // para siempre. Ahora, la primera vez que cambia el minuto, se borran los contadores de minutos
    // anteriores (ya no cuentan para nada): el mapa solo tiene los clientes del minuto actual y
    // como mucho MAX_TRACKED_CLIENTS
    private void cleanupWhenWindowChanges(long currentWindow) {
        long last = lastCleanupWindow.get();
        if (last != currentWindow && lastCleanupWindow.compareAndSet(last, currentWindow)) {
            clients.entrySet().removeIf(entry -> entry.getValue().isBefore(currentWindow));
        }
    }

    // el minuto actual; separado para poder simular el paso del tiempo en los tests
    long currentWindow() {
        return System.currentTimeMillis() / 60_000;
    }

    int trackedClients() {
        return clients.size();
    }

    private void reject(HttpServletResponse response, int retryAfterSeconds) throws IOException {
        response.setStatus(429);
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
        response.setContentType("application/json");
        response.getWriter().write("{\"error\":\"rate_limit_exceeded\",\"message\":\"Demasiadas solicitudes. Reintentá más tarde.\"}");
    }

    private static final class ClientWindow {
        private long window;
        private int requests;

        private ClientWindow(long window) {
            this.window = window;
        }

        private synchronized boolean isBefore(long currentWindow) {
            return window < currentWindow;
        }

        private synchronized boolean allow(long currentWindow, int limit) {
            if (window != currentWindow) {
                window = currentWindow;
                requests = 0;
            }
            return ++requests <= limit;
        }
    }
}
