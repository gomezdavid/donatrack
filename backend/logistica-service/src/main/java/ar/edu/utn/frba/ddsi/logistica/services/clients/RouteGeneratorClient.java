package ar.edu.utn.frba.ddsi.logistica.services.clients;

import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.PlanRouteRequestDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.PlanRouteResponseDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.TimeWindowDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import tools.jackson.databind.ObjectMapper;

import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RouteGeneratorClient {

    private final RestTemplate restTemplate;

    @Value("${app.route-generator.url}")
    private String baseUrl;

    @Value("${app.route-generator.api-key}")
    private String apiKey;

    public PlanRouteResponseDTO solicitarPlanificacion(PlanRouteRequestDTO req) {
        String startTimeIso = ZonedDateTime.now().withHour(8).withMinute(0).withSecond(0).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);
        String endTimeIso = ZonedDateTime.now().withHour(18).withMinute(0).withSecond(0).format(DateTimeFormatter.ISO_OFFSET_DATE_TIME);

        TimeWindowDTO timeWindow = new TimeWindowDTO(startTimeIso, endTimeIso);
        PlanRouteRequestDTO request = new PlanRouteRequestDTO(UUID.randomUUID().toString(), timeWindow, req.warehouse(), req.deliveries(), req.trucks(), req.callbackUrl());

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + apiKey);
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<PlanRouteRequestDTO> entity = new HttpEntity<>(request, headers);
        PlanRouteResponseDTO response = restTemplate.postForObject(
                baseUrl + "/api/v1/plan-route",
                entity,
                PlanRouteResponseDTO.class
        );
        return response;
    }
}
