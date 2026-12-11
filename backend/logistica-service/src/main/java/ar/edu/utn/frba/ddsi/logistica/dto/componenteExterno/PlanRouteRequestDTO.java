package ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno;

import java.util.List;

public record PlanRouteRequestDTO(
        String requestId,
        TimeWindowDTO timeWindow,
        WarehouseDTO warehouse,
        List<DeliveryDTO> deliveries,
        List<TruckDTO> trucks,
        String callbackUrl
) {}
