package ar.edu.utn.frba.ddsi.logistica.models.entities.mapper;

import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.DeliveryDTO;
import ar.edu.utn.frba.ddsi.logistica.dto.entrega.EntregaResponse;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;

public class MapperEntrega {
    public static EntregaResponse toResponse(Entrega entrega){
        return new EntregaResponse(
                entrega.getId(),
                entrega.getDeliveryCode(),
                entrega.getDireccion(),
                entrega.getLatitud(),
                entrega.getLongitud(),
                entrega.getPesoKg(),
                entrega.getVolumenM3(),
                entrega.getCantidad(),
                entrega.getEstado(),
                entrega.getCamionResponsable() != null ? MapperCamion.toResponse(entrega.getCamionResponsable()) : null,
                entrega.getMotivoNoRecibida()
        );
    }

    public static DeliveryDTO toDeliveryDTO(Entrega entrega) {
        return new DeliveryDTO(
                entrega.getDeliveryCode(),
                entrega.getLatitud(),
                entrega.getLongitud(),
                entrega.getDireccion(),
                entrega.getPesoKg(),
                entrega.getVolumenM3()
        );
    }
}
