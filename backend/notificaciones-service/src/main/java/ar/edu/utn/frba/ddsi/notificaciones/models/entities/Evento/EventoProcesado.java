package ar.edu.utn.frba.ddsi.notificaciones.models.entities.Evento;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

import java.time.LocalDateTime;

// los eventos del outbox que ya se procesaron. el relay garantiza "al menos una vez", asi que el
// mismo evento puede llegar dos veces: con esta tabla el segundo se descarta y no sale un mail repetido
@Getter
@NoArgsConstructor
@Entity
@Table(name = "eventos_procesados")
public class EventoProcesado implements Persistable<String> {

    // el messageId que pone el servicio que lo publico (el evento_id de su outbox)
    @Id
    @Column(name = "evento_id", length = 64)
    private String eventoId;

    @Column(name = "tipo", nullable = false, length = 40)
    private String tipo;

    @Column(name = "origen", length = 60)
    private String origen;

    @Column(name = "fecha_procesado", nullable = false)
    private LocalDateTime fechaProcesado;

    public EventoProcesado(String eventoId, String tipo, String origen) {
        this.eventoId = eventoId;
        this.tipo = tipo;
        this.origen = origen;
        this.fechaProcesado = LocalDateTime.now();
    }

    @Override
    public String getId() {
        return eventoId;
    }

    // siempre es nuevo: asi save hace un INSERT directo (y no un merge que primero consulta).
    // si dos consumidores lo insertan a la vez, la clave primaria frena al segundo
    @Override
    public boolean isNew() {
        return true;
    }
}
