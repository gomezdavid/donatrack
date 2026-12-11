package ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno;

public record StopDTO(
        Integer stopNumber,
        String deliveryCode,
        String estimatedArrivalTime
) {}