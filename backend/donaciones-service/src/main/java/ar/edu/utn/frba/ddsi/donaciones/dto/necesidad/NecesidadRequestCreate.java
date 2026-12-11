package ar.edu.utn.frba.ddsi.donaciones.dto.necesidad;


import java.time.LocalDate;
import java.util.List;


public record NecesidadRequestCreate(
        Long      beneficiarioId,
        String    descripcion,
        LocalDate fechaFinalizacion, // opcional
        List<PedidoRequestCreate> pedidos
) {}