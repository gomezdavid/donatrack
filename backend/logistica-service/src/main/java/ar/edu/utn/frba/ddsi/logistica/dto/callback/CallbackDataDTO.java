package ar.edu.utn.frba.ddsi.logistica.dto.callback;

import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.RouteResultDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.UnassignedDeliveryDTO;

import java.util.List;

public record CallbackDataDTO(
        List<RouteResultDTO> routes,
        List<UnassignedDeliveryDTO> unassignedDeliveries
) {}
