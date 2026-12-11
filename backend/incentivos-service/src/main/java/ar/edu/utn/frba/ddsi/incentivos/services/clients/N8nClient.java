package ar.edu.utn.frba.ddsi.incentivos.services.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

// dispara el flujo low-code que arma la imagen y publica en redes
// la url del webhook se setea por properties
@Component
public class N8nClient {

    private final RestTemplate http = new RestTemplate();

    @Value("${n8n.webhook-url:http://localhost:5678/webhook/insignia}")
    private String webhookUrl;

    public void difundirInsignia(Long donanteId, String nombreDonante, String insignia, String descripcion, String categoria) {
        Map<String, Object> body = Map.of(
                "donanteId", donanteId,
                "nombreDonante", nombreDonante,
                "insignia", insignia,
                "descripcion", descripcion,
                "categoria", categoria
        );
        try {
            http.postForObject(webhookUrl, body, Map.class);
        } catch (RestClientException e) {
            // si n8n no responde, lo dejamos pasar para no frenar el flujo principal
            System.err.println("[N8nClient] webhook no respondio: " + e.getMessage());
        }
    }
}
