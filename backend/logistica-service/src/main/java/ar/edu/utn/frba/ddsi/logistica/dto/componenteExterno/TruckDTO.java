package ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno;

public record TruckDTO(
        String truckId,
        Double weightCapacityKg,
        Double volumeCapacityM3
) {}