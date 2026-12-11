package ar.edu.utn.frba.ddsi.media.config;

import io.minio.MinioClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MinioConfig {
    @Bean
    MinioClient minioClient(
            @Value("${media.storage.endpoint}") String endpoint,
            @Value("${media.storage.access-key}") String accessKey,
            @Value("${media.storage.secret-key}") String secretKey,
            @Value("${media.storage.region:}") String region
    ) {
        MinioClient.Builder builder = MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey, secretKey);
        // con un s3 externo (por ejemplo cloudflare r2, que usa "auto") la region se pasa explicita:
        // sin ella el cliente de minio intenta adivinarla con un pedido extra que r2 no contesta bien
        if (region != null && !region.isBlank())
            builder.region(region);
        return builder.build();
    }
}
