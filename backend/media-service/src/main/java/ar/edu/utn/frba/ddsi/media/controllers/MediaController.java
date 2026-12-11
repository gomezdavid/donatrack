package ar.edu.utn.frba.ddsi.media.controllers;

import ar.edu.utn.frba.ddsi.media.dto.MediaMetadataResponse;
import ar.edu.utn.frba.ddsi.media.dto.MediaUploadResponse;
import ar.edu.utn.frba.ddsi.media.services.MediaStorageService;
import io.minio.GetObjectResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StreamUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;

@RestController
@RequestMapping("/media")
public class MediaController {
    private final MediaStorageService storage;
    private final String serviceSecret;

    public MediaController(MediaStorageService storage, @Value("${media.service-secret}") String serviceSecret) {
        this.storage = storage;
        this.serviceSecret = serviceSecret;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public MediaUploadResponse upload(@RequestHeader("X-Media-Service-Key") String key,
                                      @RequestParam("file") MultipartFile file) throws Exception {
        authorize(key);
        return new MediaUploadResponse(storage.upload(file));
    }

    @GetMapping("/{mediaId}/metadata")
    public MediaMetadataResponse metadata(@RequestHeader("X-Media-Service-Key") String key,
                                          @PathVariable String mediaId) throws Exception {
        authorize(key);
        return storage.metadata(mediaId);
    }

    @GetMapping("/{mediaId}")
    public ResponseEntity<byte[]> download(@RequestHeader("X-Media-Service-Key") String key,
                                           @PathVariable String mediaId) throws Exception {
        authorize(key);
        try (GetObjectResponse object = storage.download(mediaId)) {
            byte[] bytes = StreamUtils.copyToByteArray(object);
            MediaType type = MediaType.parseMediaType(object.headers().get("Content-Type"));
            return ResponseEntity.ok().contentType(type)
                    .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                    .body(bytes);
        }
    }

    @DeleteMapping("/{mediaId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@RequestHeader("X-Media-Service-Key") String key, @PathVariable String mediaId) throws Exception {
        authorize(key);
        storage.delete(mediaId);
    }

    // comparacion en tiempo constante, como los secretos de servicio en auth
    private void authorize(String presented) {
        boolean valido = presented != null && java.security.MessageDigest.isEqual(
                serviceSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                presented.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        if (!valido) throw new org.springframework.web.server.ResponseStatusException(HttpStatus.UNAUTHORIZED);
    }
}
