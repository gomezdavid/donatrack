package ar.edu.utn.frba.ddsi.logistica.dto.graphql;

import java.time.LocalDateTime;

// un destino de la ruta. De la entrega solo se guarda el id; los datos se buscan en lote
public record ParadaNodo(
        Long rutaId,
        Integer orden,
        LocalDateTime horarioEstimadoLlegada,
        Long entregaId
) {}
