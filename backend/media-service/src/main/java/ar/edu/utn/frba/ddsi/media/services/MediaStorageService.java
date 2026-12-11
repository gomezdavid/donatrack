package ar.edu.utn.frba.ddsi.media.services;

import ar.edu.utn.frba.ddsi.media.dto.MediaMetadataResponse;
import io.minio.GetObjectResponse;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;
import java.util.UUID;

@Service
public class MediaStorageService {
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final MinioClient minio;
    private final String bucket;

    public MediaStorageService(MinioClient minio, @Value("${media.storage.bucket}") String bucket) {
        this.minio = minio;
        this.bucket = bucket;
    }

    @PostConstruct
    public void ensureBucketExists() {
        Exception lastError = null;
        for (int attempt = 1; attempt <= 30; attempt++) {
            try {
                if (!minio.bucketExists(io.minio.BucketExistsArgs.builder().bucket(bucket).build()))
                    minio.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
                return;
            } catch (Exception e) {
                lastError = e;
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Interrumpido esperando al almacenamiento de objetos", interrupted);
                }
            }
        }
        throw new IllegalStateException("No se pudo conectar con el almacenamiento de objetos o crear el bucket " + bucket, lastError);
    }

    public String upload(MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) throw new IllegalArgumentException("El archivo está vacío");
        if (file.getSize() > MAX_BYTES) throw new IllegalArgumentException("La imagen supera el máximo de 10 MB");
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType.toLowerCase()))
            throw new IllegalArgumentException("Solo se permiten imágenes JPEG, PNG o WebP");
        String mediaId = UUID.randomUUID().toString();
        minio.putObject(PutObjectArgs.builder()
                .bucket(bucket).object(mediaId).stream(file.getInputStream(), file.getSize(), -1)
                .contentType(contentType).build());
        return mediaId;
    }

    public MediaMetadataResponse metadata(String mediaId) throws Exception {
        StatObjectResponse stat = minio.statObject(StatObjectArgs.builder().bucket(bucket).object(validateId(mediaId)).build());
        return new MediaMetadataResponse(mediaId, stat.contentType(), stat.size());
    }

    public GetObjectResponse download(String mediaId) throws Exception {
        return minio.getObject(GetObjectArgs.builder().bucket(bucket).object(validateId(mediaId)).build());
    }

    public void delete(String mediaId) throws Exception {
        minio.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(validateId(mediaId)).build());
    }

    private String validateId(String mediaId) {
        try { return UUID.fromString(mediaId).toString(); }
        catch (RuntimeException e) { throw new IllegalArgumentException("mediaId inválido"); }
    }
}
