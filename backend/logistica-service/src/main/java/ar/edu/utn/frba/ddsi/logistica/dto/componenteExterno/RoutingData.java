package ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno;

import java.util.List;

public record RoutingData(
        List<RouteResultDTO> routes,
        List<UnassignedDeliveryDTO> unassignedDeliveries
) {}

