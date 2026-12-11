package ar.edu.utn.frba.ddsi.donaciones.services.clients;

import io.micrometer.observation.ObservationRegistry;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;

@Component
public class MediaServiceClient {
    private final WebClient webClient;
    private final String serviceKey;

    public MediaServiceClient(@Value("${media.service.url:http://localhost:8086}") String baseUrl,
                              @Value("${media.service.secret:local-media-service-secret}") String serviceKey,
                              ObjectProvider<ObservationRegistry> observaciones) {
        // con el registry de spring las subidas y bajadas quedan en la misma traza que el pedido original
        this.webClient = WebClient.builder().baseUrl(baseUrl).codecs(c -> c.defaultCodecs().maxInMemorySize(16 * 1024 * 1024))
                .observationRegistry(observaciones.getIfAvailable(() -> ObservationRegistry.NOOP)).build();
        this.serviceKey = serviceKey;
    }

    public String upload(MultipartFile file) throws IOException {
        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("file", new ByteArrayResource(file.getBytes()) {
            @Override public String getFilename() { return file.getOriginalFilename(); }
        }, MediaType.parseMediaType(file.getContentType()));
        return webClient.post().uri("/media").header("X-Media-Service-Key", serviceKey)
                .body(BodyInserters.fromMultipartData(body.build())).retrieve()
                .bodyToMono(UploadResponse.class).block().mediaId();
    }

    public ResponseEntity<byte[]> download(String mediaId) {
        return webClient.get().uri("/media/{id}", mediaId).header("X-Media-Service-Key", serviceKey)
                .retrieve().toEntity(byte[].class).block();
    }

    public void delete(String mediaId) {
        webClient.delete().uri("/media/{id}", mediaId).header("X-Media-Service-Key", serviceKey)
                .retrieve().toBodilessEntity().block();
    }

    private record UploadResponse(String mediaId) {}
}
