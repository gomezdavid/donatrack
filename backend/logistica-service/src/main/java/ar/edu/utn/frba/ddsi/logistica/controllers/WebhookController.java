package ar.edu.utn.frba.ddsi.logistica.controllers;

import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.WebhookPayload;
import ar.edu.utn.frba.ddsi.logistica.services.RutaService;
import com.fasterxml.jackson.core.JsonProcessingException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.ObjectMapper;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/api/webhook")
@RequiredArgsConstructor
public class WebhookController {


    @Value("${app.webhook.client-secret}")
    private String clientSecret;

    private final RutaService rutaService;
    private final ObjectMapper objectMapper;

    @PostMapping
    public ResponseEntity<Void> recibirRutas(
            @RequestHeader("X-Signature") String firma,
            @RequestBody String reqBody) {
        if (!verificarFirma(reqBody, firma)) {
            System.err.println("❌ Firma del Webhook inválida.");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        WebhookPayload payload = objectMapper.readValue(reqBody, WebhookPayload.class);

        CompletableFuture.runAsync(() -> {
            try {
                rutaService.procesarRutas(payload);
            } catch (Exception e) {
                System.err.println("Error procesando rutas en segundo plano: " + e.getMessage());
            }
        });

        return ResponseEntity.ok().build();
    }


    private boolean verificarFirma(String reqBody, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            SecretKeySpec key = new SecretKeySpec(
                    clientSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"
            );
            mac.init(key);
            byte[] hash = mac.doFinal(reqBody.getBytes(StandardCharsets.UTF_8));
            String expected = "sha256=" + HexFormat.of().formatHex(hash);

            return MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8)
            );
        } catch (Exception e) {
            return false;
        }
    }
}
