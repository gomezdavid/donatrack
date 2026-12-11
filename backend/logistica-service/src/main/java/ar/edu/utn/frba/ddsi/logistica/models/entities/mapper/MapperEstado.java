package ar.edu.utn.frba.ddsi.logistica.models.entities.mapper;

import ar.edu.utn.frba.ddsi.logistica.dto.donacionAsignada.NuevoEstadoRequest;
import ar.edu.utn.frba.ddsi.logistica.exceptions.BusinessException;
import ar.edu.utn.frba.ddsi.logistica.models.entities.camion.Camion;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.Entrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoEntrega;
import ar.edu.utn.frba.ddsi.logistica.models.entities.entrega.EstadoSubDonacion;

import java.time.LocalDateTime;



public class MapperEstado {
    public static NuevoEstadoRequest toEstadoDTO(Camion camion, Entrega entrega){
        return toEstadoDTO(camion, entrega, MapperEstado.getRazon(entrega.getEstado()));
    }

    // para cuando la razon la escribe una persona (ej: el motivo de una entrega fallida)
    public static NuevoEstadoRequest toEstadoDTO(Camion camion, Entrega entrega, String razon){
        return new NuevoEstadoRequest(
                LocalDateTime.now(),
                MapperEstado.cambiarEstado(entrega.getEstado()),
                razon,
                null,
                camion.getUsuarioId()
        );
    }

    private static EstadoSubDonacion cambiarEstado(EstadoEntrega estado){
        switch (estado){
            case ASIGNADA -> {return EstadoSubDonacion.ListoEntrega;}
            case ENTREGADA -> {return EstadoSubDonacion.Entregado;}
            case EN_TRASLADO -> {return EstadoSubDonacion.EnTraslado;}
            case NO_RECIBIDA -> { return EstadoSubDonacion.EntregaFallida; }
            case PENDIENTE -> { return  EstadoSubDonacion.Asignado;}
            default -> throw new BusinessException("Estado no esperado");
        }
    }

    private static String getRazon(EstadoEntrega estado){
        switch (estado){
            case ASIGNADA -> {return "la subdonacion fue asignada a un camion para su entrega";}
            case ENTREGADA -> {return "la subdonacion fue entregada exitosamente";}
            case EN_TRASLADO -> {return "la subdonacion se encuentra actualmente en translado";}
            case NO_RECIBIDA -> {return "la entrega no pudo concretarse";}
            case PENDIENTE -> {return "la volvio al depósito";}
            default -> throw new BusinessException("Estado no esperado");
        }
    }
}
