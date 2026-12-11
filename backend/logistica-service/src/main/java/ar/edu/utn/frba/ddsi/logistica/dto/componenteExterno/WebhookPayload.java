package ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno;

import com.fasterxml.jackson.annotation.JsonProperty;

public record WebhookPayload(
        @JsonProperty("event_id")    String eventId,
        @JsonProperty("event_type")  String eventType,
        @JsonProperty("request_id")  String requestId,
        @JsonProperty("timestamp")   String timestamp,
        @JsonProperty("data")        RoutingData data,
        @JsonProperty("error")       RoutingError error
) {}
