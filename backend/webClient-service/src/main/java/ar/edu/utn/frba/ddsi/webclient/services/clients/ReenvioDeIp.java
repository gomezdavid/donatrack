package ar.edu.utn.frba.ddsi.webclient.services.clients;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;

/**
 * Cuando el webclient le habla a los backends a traves del gateway, el gateway limita pedidos por ip.
 * Sin esto todos los usuarios llegarian con la ip del webclient y compartirian un mismo limite, asi
 * que hacemos lo que hace cualquier proxy: agregar a X-Forwarded-For la ip de quien nos hablo.
 */
final class ReenvioDeIp {
    private static final String HEADER = "X-Forwarded-For";

    private ReenvioDeIp() {
    }

    static ExchangeFilterFunction filtro() {
        return (pedido, siguiente) -> {
            String cadena = cadenaDeIps();
            if (cadena == null) return siguiente.exchange(pedido);
            return siguiente.exchange(ClientRequest.from(pedido).headers(h -> h.set(HEADER, cadena)).build());
        };
    }

    // fuera de un request de un usuario (tareas internas) no hay ip que pasar
    private static String cadenaDeIps() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos))
            return null;
        HttpServletRequest request = atributos.getRequest();
        String previa = request.getHeader(HEADER);
        String ip = request.getRemoteAddr();
        return previa == null || previa.isBlank() ? ip : previa + ", " + ip;
    }
}
