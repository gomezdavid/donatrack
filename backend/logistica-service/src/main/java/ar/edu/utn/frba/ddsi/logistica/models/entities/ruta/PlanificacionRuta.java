package ar.edu.utn.frba.ddsi.logistica.models.entities.ruta;

import ar.edu.utn.frba.ddsi.logistica.dto.componenteExterno.UnassignedDeliveryDTO;
import ar.edu.utn.frba.ddsi.logistica.models.PersistenteActivable;
import dev.morphia.annotations.Entity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter @Setter
@NoArgsConstructor
@SuperBuilder
@Entity("planificaciones")
public class PlanificacionRuta extends PersistenteActivable {
    private String requestId;            // id devuelto por el componente externo
    private LocalDate fechaPlanificacion;
    private List<String> deliveryCodes;  // entregas enviadas al componente
    private List<String> deliveriesNoAsignadas; // las que el componente no pudo asignar
    private EstadoPlanificacion estado;
    private LocalDateTime fechaSolicitud;
    private LocalDateTime fechaRespuesta;

    public PlanificacionRuta(String requestId, List<String> deliveryCodes) {
        this.requestId = requestId;
        this.deliveryCodes = deliveryCodes;
        this.estado = EstadoPlanificacion.PENDIENTE;
        this.fechaSolicitud = LocalDateTime.now();
        this.fechaPlanificacion = LocalDate.now();
    }

    public void completarPlanifiacion( List<String> noAsignadas) {
        estado = EstadoPlanificacion.COMPLETADA;
        fechaRespuesta = LocalDateTime.now();
        deliveriesNoAsignadas = noAsignadas;
    }
}
