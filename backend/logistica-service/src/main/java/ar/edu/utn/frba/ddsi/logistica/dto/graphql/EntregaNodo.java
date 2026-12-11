package ar.edu.utn.frba.ddsi.logistica.dto.graphql;

import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;

import java.time.LocalDateTime;

// la entrega sin el camion: el camion se busca aparte y en lote, solo si la consulta lo pide
public record EntregaNodo(
        Long id,
        String deliveryCode,
        EstadoEntrega estado,
        Long donanteId,
        Long beneficiarioId,
        String direccion,
        Double latitud,
        Double longitud,
        Double pesoKg,
        Double volumenM3,
        Double cantidad,
        String imagen,
        LocalDateTime fechaAlta,
        LocalDateTime fechaModificacion
) {
    public static EntregaNodo de(Entrega entrega) {
        return new EntregaNodo(
                entrega.getId(),
                entrega.getDeliveryCode(),
                entrega.getEstado(),
                entrega.getDonanteId(),
                entrega.getBeneficiarioId(),
                entrega.getDireccion(),
                entrega.getLatitud(),
                entrega.getLongitud(),
                entrega.getPesoKg(),
                entrega.getVolumenM3(),
                entrega.getCantidad(),
                entrega.getImagen(),
                entrega.getFechaAlta(),
                entrega.getFechaModificacion()
        );
    }
}
