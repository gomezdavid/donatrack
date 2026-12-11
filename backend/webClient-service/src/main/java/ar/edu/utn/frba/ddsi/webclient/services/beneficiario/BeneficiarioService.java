package ar.edu.utn.frba.ddsi.webclient.services.beneficiario;

import ar.edu.utn.frba.ddsi.webclient.dtos.frontend.beneficiario.*;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.Pagina;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.EstadoSubDonacionRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.EstadoSubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.donaciones.donacion.SubDonacionResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.ConfirmarEntregaRequest;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.EntregaResponse;
import ar.edu.utn.frba.ddsi.webclient.dtos.services.logistica.UbicacionResponse;
import ar.edu.utn.frba.ddsi.webclient.exceptions.BadRequestException;
import ar.edu.utn.frba.ddsi.webclient.services.clients.ClientApiCaller;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BeneficiarioService {

    public static final int MAX_FOTOS = 5;
    private static final long MAX_BYTES_FOTO = 10L * 1024 * 1024;
    private static final Set<String> TIPOS_FOTO = Set.of("image/jpeg", "image/png", "image/webp");

    private final ClientApiCaller apiCaller;

    @Value("${donaciones.service.url}")
    private String donacionesUrl;

    @Value("${logistica.service.url}")
    private String logisticaUrl;

    public Pagina<SubDonacionResponse> getDonaciones(Long id) {
        URI uri = UriComponentsBuilder
                .fromUriString(donacionesUrl)
                .path("/donaciones/subdonaciones")
                .queryParam("beneficiarioId", id)
                .queryParam("estado", "EnTraslado")
                .build().toUri();

        return apiCaller.get(uri, new ParameterizedTypeReference<Pagina<SubDonacionResponse>>() {});
    }

    public Pagina<EntregaResponse> getEntregas(Long id, List<Long> ids) {
        URI uri = UriComponentsBuilder
                .fromUriString(logisticaUrl)
                .path("/entregas")
                .queryParam("ids", ids)
                .queryParam("beneficiarioId", id)
                .queryParam("estado", "EN_TRASLADO")
                .build().toUri();

        return apiCaller.get(uri, new ParameterizedTypeReference<Pagina<EntregaResponse>>() {});
    }

    public Pagina<UbicacionResponse> getUbicaciones(List<Long> ids) {
        URI uri = UriComponentsBuilder
                .fromUriString(logisticaUrl)
                .path("/logistica-service/ubicacion")
                .queryParam("camionIds", ids)
                .build().toUri();

        return apiCaller.get(uri, new ParameterizedTypeReference<Pagina<UbicacionResponse>>() {});
    }

    // las fotos se revisan antes de confirmar: si alguna no sirve no se confirma la entrega
    // (antes se confirmaba primero y una foto rechazada dejaba la entrega sin fotos)
    public static List<MultipartFile> validarFotos(List<MultipartFile> fotos) {
        List<MultipartFile> cargadas = fotos == null ? List.of()
                : fotos.stream().filter(f -> f != null && !f.isEmpty()).toList();

        if (cargadas.isEmpty())
            throw new BadRequestException("Subí al menos una foto de la entrega.");
        if (cargadas.size() > MAX_FOTOS)
            throw new BadRequestException("Podés subir hasta " + MAX_FOTOS + " fotos por entrega.");
        for (MultipartFile foto : cargadas) {
            if (!TIPOS_FOTO.contains(foto.getContentType()))
                throw new BadRequestException("La foto " + foto.getOriginalFilename() + " no es JPG, PNG o WEBP.");
            if (foto.getSize() > MAX_BYTES_FOTO)
                throw new BadRequestException("La foto " + foto.getOriginalFilename() + " supera los 10 MB.");
        }
        return cargadas;
    }

    // devuelve cuantas fotos no se pudieron subir (la entrega ya quedo confirmada igual)
    public int confirmarEntrega(Long donId, String comentario, List<MultipartFile> fotos) {
        List<MultipartFile> cargadas = validarFotos(fotos);
        URI uri = URI.create(logisticaUrl + "/entregas/" + donId + "/confirmar");

        ConfirmarEntregaRequest req = new ConfirmarEntregaRequest(
                "ENTREGADA",
                comentario == null || comentario.isBlank() ? "Entrega recibida exitosamente" : comentario.trim()
        );

        EstadoSubDonacionResponse res = apiCaller.post(uri, req, EstadoSubDonacionResponse.class);
        log.info("entrega actualizada");

        if (res == null || res.id() == null) {
            log.warn("La confirmacion de la entrega {} no devolvio el cambio de estado: no se suben las fotos", donId);
            return cargadas.size();
        }

        // las fotos van al cambio de estado "Entregado" que devolvio la confirmacion
        URI fotosUri = URI.create(donacionesUrl + "/imagenes/estados/" + res.id());
        int fallidas = 0;
        log.info("enviando imagenes");
        for (MultipartFile foto : cargadas) {
            try {
                apiCaller.postImg(fotosUri, foto, String.class);
            } catch (RuntimeException e) {
                fallidas++;
                log.warn("No se pudo subir la foto {} de la entrega {}: {}", foto.getOriginalFilename(), donId, e.getMessage());
            }
        }
        log.info("imagenes enviadas");
        return fallidas;
    }

    // la entidad avisa que la entrega no le llego en el dia: la donacion pasa a "Entrega fallida"
    // con el motivo como justificacion y se notifica a la entidad, al donante y a los admins
    public void informarNoRecibida(Long donId, String motivo) {
        if (motivo == null || motivo.isBlank())
            throw new BadRequestException("Contanos qué pasó con la entrega.");

        URI uri = URI.create(logisticaUrl + "/entregas/" + donId + "/confirmar");
        apiCaller.post(uri, new ConfirmarEntregaRequest("NO_RECIBIDA", motivo.trim()), EstadoSubDonacionResponse.class);
    }
}
